# Book Worm code review report

Scope: `backend/`, `frontend/src/**`, `api/openapi.yaml`, rules in `docs/data-model.md`.
Method: static reading of the code. I did not run the backend or the test suites. Race conditions below come from reading the transaction flow and have not been reproduced. `npm audit --omit=dev` reported 0 vulnerabilities.

Summary: 1 Critical, 3 High, 8 Medium, 10 Low.

## Known issue: paying then cancelling leaves `copiesSold` increased

Confirmed, and it is a bug. See H1.

---

## Critical

### C1. Double cancel can refund twice and mint gift points
- Files: [`OrderService.java:133-143`](backend/src/main/java/com/bookworm/order/OrderService.java:133), [`PaymentService.java:116-127`](backend/src/main/java/com/bookworm/payment/PaymentService.java:116)
- What is wrong: `cancel()` loads the order and checks `isCancellable()` with no lock. `refundOrder()` then reads the SUCCESS payments before it takes the member row lock (line 124). Two concurrent cancel requests can both see `CONFIRMED` and `SUCCESS`. Both call `gateway.refund`. Both then wait for the member lock in turn and each adds `giftPointsRedeemed` back. N parallel requests restore the points N times.
- Why it matters: gift points are worth INR 1 each and can be redeemed against later orders. An authenticated member can mint spendable money, and a real gateway would be refunded more than once. The sequential double cancel is covered by a test (`OrderPaymentApiTest.java:162`). The concurrent one is not.
- Fix:
  1. Lock the order first: add `@Lock(PESSIMISTIC_WRITE) findByIdAndMemberIdForUpdate` to `OrderRepository` and use it in `cancel`, `pay`, `requestReturn` and `modifyAddress`. Re-check the status after the lock is acquired.
  2. Optionally add `@Version` to `Order`, so a lost race fails with an optimistic lock error that maps to 409.
  3. Add a concurrency test (N threads cancelling the same order) and assert the balance is restored exactly once.

---

## High

### H1. `copiesSold` is never reversed on cancel or refund (known issue)
- Files: [`PaymentService.java:93-95`](backend/src/main/java/com/bookworm/payment/PaymentService.java:93) (increment on pay), [`OrderService.java:133-143`](backend/src/main/java/com/bookworm/order/OrderService.java:133) and [`PaymentService.java:116-127`](backend/src/main/java/com/bookworm/payment/PaymentService.java:116) (no decrement).
- What is wrong: pay adds each item quantity to `Book.copiesSold`. Cancel refunds the payment and restores the points but leaves the counter alone. There is no test for it. The existing test only checks the increment (`OrderPaymentApiTest.java:81`).
- Should cancel reverse it? Yes. A cancelled order is refunded, so the sale is void. The counter drives the default catalogue sort (`CatalogService.java:108`), the "Bestsellers this Month" ranking (`BookRepository.java:10`) and the "copies sold" figure on the detail page. Pay-then-cancel loops therefore inflate rankings and the public sales number.
- Returns: decrement when a return is completed and refunded. `RETURNED` is never set anywhere (see M2). Do not decrement on `RETURN_REQUESTED`.
- Fix: in `refundOrder` (or in `cancel` right after it), for each order item run an atomic update, never read-modify-write:
  ```java
  @Modifying @Query("update Book b set b.copiesSold = b.copiesSold - :n where b.id = :id and b.copiesSold >= :n")
  int decrementCopiesSold(Long id, int n);
  ```
  Make `pay` use the matching atomic `+ :n` update (see M3). Add a test: pay, cancel, then assert `copiesSold` is back to its original value.

### H2. Concurrent double payment relies on an accidental constraint
- File: [`PaymentService.java:59-106`](backend/src/main/java/com/bookworm/payment/PaymentService.java:59)
- What is wrong: the order is read and its status checked at lines 60-64 with no lock. The lock at line 67 is on the member, not the order. Two simultaneous `POST /orders/{id}/payments` calls both pass the `PENDING_PAYMENT` check. Both call `gateway.charge` (line 73). The second then waits on the member lock and works from its stale copy of the order. The only thing stopping a second SUCCESS payment, a second shipment and a second gift-point deduction is the `UNIQUE` on `shipment.order_id` (`schema.sql:184`), which rolls the second transaction back after the charge has already gone out.
- Why it matters: with a real gateway the customer is charged twice, and the DB is the only guard. The frontend disables the button while busy, but the server must not depend on that.
- Fix: lock the order row before the status check (same repository method as C1), then re-check `PENDING_PAYMENT`. Optionally accept an `Idempotency-Key` header and store it on `payment`.

### H3. Frontend shows "purchase successful" after a declined payment
- Files: [`PaymentPage.tsx:44-46`](frontend/src/pages/PaymentPage.tsx:44), [`ConfirmationPage.tsx:27-29`](frontend/src/pages/ConfirmationPage.tsx:27)
- What is wrong: a declined card returns HTTP 201 with `status: "FAILED"` (`PaymentService.java:82-87`, covered by `OrderPaymentApiTest.java:99-110`). `PaymentPage.submit` ignores the returned payment, calls `refresh()` and navigates to the confirmation page. `ConfirmationPage` never checks the order status, so it says "Your purchase of the following reads is successful" for an order still in `PENDING_PAYMENT`.
- Why it matters: the customer believes the order is paid. The cart is not cleared and the order is not confirmed.
- Fix: in `submit`, use the result: `const p = await api.payOrder(id, request); if (p.status !== 'SUCCESS') { setProblem('Your payment was declined. Please try another method.'); return; }`. In `ConfirmationPage`, show the success view only when `order.status !== 'PENDING_PAYMENT'`.

---

## Medium

### M1. Returns never refund, never restore gift points, and the order never reaches `RETURNED`
- File: [`OrderService.java:145-163`](backend/src/main/java/com/bookworm/order/OrderService.java:145)
- What is wrong: `requestReturn` sets `RETURN_REQUESTED` and creates a return shipment, and that is all. `docs/data-model.md` says gift points are "restored on cancel or refund". Nothing in the code moves an order to `SHIPPED`, `DELIVERED` or `RETURNED`, so no refund path for returns exists. Only seeded data is ever `DELIVERED`.
- Why it matters: the rules for refunds, points and `copiesSold` after a return cannot be met. A refunded return would leave the money, the points and the counter wrong.
- Fix: add a completion step (an admin or scheduler transition `RETURN_REQUESTED` to `RETURNED`) that calls `refundOrder`, restores the points and decrements `copiesSold` (see H1). Guard it with the same order row lock as C1. If this is out of scope for the demo, state that in `docs/data-model.md`.

### M2. `copiesSold` increment is a lost-update race
- File: [`PaymentService.java:93-95`](backend/src/main/java/com/bookworm/payment/PaymentService.java:93)
- What is wrong: `book.setCopiesSold(book.getCopiesSold() + qty)` is read, add, write on an entity with no lock or `@Version`. Two payments for the same book in different transactions overwrite each other, and a sale is lost. The member lock does not help because the two payments belong to different members.
- Fix: use an atomic `update Book b set b.copiesSold = b.copiesSold + :n where b.id = :id` (the counterpart of the decrement in H1).

### M3. Paying an older pending order wipes the current cart, and pending orders pile up
- Files: [`PaymentService.java:96`](backend/src/main/java/com/bookworm/payment/PaymentService.java:96), [`OrderService.java:82-120`](backend/src/main/java/com/bookworm/order/OrderService.java:82)
- What is wrong:
  - `pay` calls `cart.reset(owner)`, which deletes all of the member's cart items and the coupon, whatever order is being paid. A member who checks out, adds other books and then pays the earlier pending order loses the new cart.
  - Every "Pay Now" click on the cart creates a new `PENDING_PAYMENT` order. Orders never expire. Gift points are not reserved, so several pending orders can each claim the same points and the later ones fail with 409.
- Fix: reuse or cancel the member's open pending order at checkout. Clear only the cart lines that match the paid order's items. Expire pending orders after a set period (for example 30 minutes).

### M4. No limit on payment attempts per order
- File: [`PaymentService.java:73-87`](backend/src/main/java/com/bookworm/payment/PaymentService.java:73)
- What is wrong: a declined payment leaves the order `PENDING_PAYMENT` and can be retried without limit. Each attempt stores a `FAILED` payment row. With a real gateway this is a card-testing oracle.
- Fix: cap failed attempts per order (for example 5) and per member per hour. Return 429 or 409 once the cap is reached.

### M5. Unauthenticated guest sessions are unlimited, and expired tokens are never purged
- Files: [`AuthService.java:64-75`](backend/src/main/java/com/bookworm/member/AuthService.java:64), [`TokenService.java:51-62`](backend/src/main/java/com/bookworm/security/TokenService.java:51)
- What is wrong: every `POST /auth/guest` inserts a `member` row and a `session_token` row with no rate limit. An expired token is deleted only if someone presents it again. The frontend calls `startGuest` on every page load that has no token, so ordinary use creates guest rows too.
- Fix: rate limit by IP. Add a scheduled `delete from session_token where expires_at < now()` and remove guest members that have no cart, order or review. Or make browse-only guests tokenless, since the public catalogue endpoints already work without a token.

### M6. Login lockout can be used to lock out a victim, and its map grows without bound
- File: [`LoginAttemptService.java`](backend/src/main/java/com/bookworm/security/LoginAttemptService.java)
- What is wrong: the key is the email alone. Anyone can send 5 bad logins for `demo@bookworm.example` and block the real user for 5 minutes, repeatedly. An entry is also created for every email string tried, including unknown ones, and nothing removes an entry unless that email later logs in successfully. That is a memory growth path.
- Fix: key by email plus client IP (or add a per-IP throttle on top of the email key). Evict expired entries with a scheduled sweep or a bounded cache (Caffeine with `expireAfterWrite`).

### M7. Reviews are unrestricted: unlimited per member and no purchase required
- File: [`CatalogService.java:215-230`](backend/src/main/java/com/bookworm/catalog/CatalogService.java:215)
- What is wrong: any registered member can post any number of reviews on any book. This allows rating inflation and spam. The text (max 100) and stars (1 to 5) limits are enforced correctly in `ReviewInput` and in the schema.
- Fix: one review per (member, book): `UNIQUE (member_id, book_id)` plus a 409 on repeat. Decide whether purchase is required and document it in `docs/data-model.md`.

### M8. No database CHECK constraints behind the "never negative" rules
- File: [`schema.sql`](backend/src/main/resources/schema.sql)
- What is wrong: `member.gift_points`, `book.copies_sold`, `order_item.quantity`, `orders.total` and `payment.amount` have no CHECK. Only `cart_item.quantity` and `review.stars` do. The application code does guard points and totals, but with the races in C1, H2 and M2 a second line of defence is missing.
- Fix: add `CHECK (gift_points >= 0)`, `CHECK (copies_sold >= 0)`, `CHECK (quantity BETWEEN 1 AND 10)` on `order_item`, `CHECK (total >= 0)` and `CHECK (amount >= 0)`. A violation is already mapped to 409 by `GlobalExceptionHandler`.

---

## Low

### L1. Authorization is opt-in per method
- Files: [`CurrentMemberResolver.java`](backend/src/main/java/com/bookworm/security/CurrentMemberResolver.java), [`TokenAuthFilter.java:13`](backend/src/main/java/com/bookworm/security/TokenAuthFilter.java:13)
- What is wrong: the filter never rejects, and a route is protected only if its controller method has a `@CurrentMember` parameter. A new endpoint that omits it is public by default. I checked every current controller and all non-public routes have it.
- Fix: add a test that walks all `@RequestMapping` handler methods and asserts that each one either has `@CurrentMember` or is on an allow-list of public routes.

### L2. Generated demo password is written to the log
- File: [`DataSeeder.java:305-316`](backend/src/main/java/com/bookworm/seed/DataSeeder.java:305)
- What is wrong: `generatedPassword=...` is logged at INFO. This is documented in `docs/data-model.md` and only applies when `BOOKWORM_DEMO_PASSWORD` is unset, but it breaks the "no passwords in logs" rule.
- Fix: print it to stdout only in a `dev` profile, or fail startup without the env var. If the exception is kept, state it in the security rules.

### L3. Integrity violations log the full exception
- File: [`GlobalExceptionHandler.java:87`](backend/src/main/java/com/bookworm/exception/GlobalExceptionHandler.java:87)
- What is wrong: `log.warn("...", e)` writes the stack trace, and the Hibernate message can include column values. The response is generic, so this is server side only.
- Fix: log only the exception class and the constraint name.

### L4. No security headers or CSP, and image URLs are not checked
- Files: `frontend/index.html`, [`BookCover.tsx:11`](frontend/src/components/BookCover.tsx:11), [`WritersPage.tsx:57`](frontend/src/pages/WritersPage.tsx:57), [`BookDetailPage.tsx:99`](frontend/src/pages/BookDetailPage.tsx:99)
- What is wrong: the backend adds no `X-Content-Type-Options`, `Cache-Control: no-store` on authenticated responses, or `Content-Security-Policy`. Cover and photo URLs from the API go straight into `<img src>`. They are seeded and an `<img>` does not run script, so the risk is low today.
- Fix: add a small servlet filter that sets those headers, and a CSP such as `default-src 'self'; img-src 'self' data:` on the frontend host. Accept only paths starting with `/covers/` in the image components.

### L5. Contract drift between spec, backend and `types.ts`
- Files: [`openapi.yaml:288`](api/openapi.yaml:288), [`openapi.yaml:345`](api/openapi.yaml:345), [`types.ts`](frontend/src/api/types.ts)
- What is wrong:
  - The spec says `q` searches "title, author and description". The backend searches title, short description and author (`BookSpecifications.java:26-29`), not the long description.
  - `/books/home` has no `security: []` although it is public. `/members/me` and `/auth/logout` are documented as 401 for guests, but the backend accepts guests (`allowGuest = true`).
  - Many operations (`PUT/DELETE` addresses, cart item and coupon routes, `/orders/{id}` and its actions) omit the 401 response the backend returns.
  - `types.ts` is hand written and has no `Shipment` or `ShippingEstimate` type.
- Fix: correct the spec text and security entries, add the 401 responses, and generate `types.ts` from the spec (for example `openapi-typescript`) with a CI check.

### L6. Stale frontend handling of guest 401 on home
- Files: [`endpoints.ts:60`](frontend/src/api/endpoints.ts:60), [`CataloguePage.tsx:83-84`](frontend/src/pages/CataloguePage.tsx:83)
- What is wrong: the code assumes `/books/home` can return 401 for guests. The backend returns the default recommendations for guests and anonymous callers, so this branch is dead code.
- Fix: remove the catch and the `skipUnauthorizedHandler` flag for this call.

### L7. Category links on the detail page search by name instead of filtering by category
- Files: [`BookDetailPage.tsx:89`](frontend/src/pages/BookDetailPage.tsx:89), [`BookDetailPage.tsx:120`](frontend/src/pages/BookDetailPage.tsx:120)
- What is wrong: the links go to `/?q=<category name>`, which is a text search. Slug filtering is only available through the sidebar. Results can differ from the category (a book matches only if the name appears in its title, short description or author).
- Fix: link to `/?category=<slug>` and have `CataloguePage` read it from the URL on first render.

### L8. Accessibility details
- Files: [`CataloguePage.tsx:25-26`](frontend/src/pages/CataloguePage.tsx:25), [`Header.tsx:55-67`](frontend/src/components/Header.tsx:55), [`StarRating.tsx:23-36`](frontend/src/components/StarRating.tsx:23), [`ReviewForm.tsx:44`](frontend/src/components/ReviewForm.tsx:44)
- What is wrong:
  - Section ids are built from titles with spaces (`sec-Recommended for You`), which is an invalid `id` and `aria-labelledby` target.
  - The user menu has `role="menu"` but focus does not move into it, and the menuitems have no arrow key handling.
  - The star selector is a `radiogroup` with a tab stop on every star and no arrow key behaviour.
  - The review textarea placeholder is the literal "Placeholder text".
- Fix: use slug ids, move focus to the first menuitem on open, add roving tabindex and arrow keys to the star group, and use a real placeholder or none.

### L9. A declined payment clears the whole card form
- File: [`PaymentForm.tsx:46-47`](frontend/src/components/PaymentForm.tsx:46)
- What is wrong: `setValues(BLANK)` runs before `onSubmit` resolves, so after a decline the user has to retype everything. Clearing on success is right, but clearing on failure is not needed.
- Fix: clear only the CVV before submitting and clear everything after a successful result. This fits with the H3 fix.

### L10. Cancel deadline starts at checkout, and a cancelled order's shipment stays PENDING
- Files: [`OrderService.java:104-105`](backend/src/main/java/com/bookworm/order/OrderService.java:104), [`OrderService.java:140`](backend/src/main/java/com/bookworm/order/OrderService.java:140)
- What is wrong: `cancelDeadline = createdAt + 48h` follows the rule as written, but `createdAt` is the checkout time. An order paid 48 hours or more after checkout is confirmed and not cancellable at all. On cancel the shipment is set back to `PENDING`, and there is no `CANCELLED` shipment status.
- Fix: decide whether the window runs from payment. If so, set `cancelDeadline` in `pay`. Add `CANCELLED` to `ShipmentStatus` and the spec enum.

---

## Checked and fine

- Loopback binding: `server.address=127.0.0.1` ([`application.properties:4`](backend/src/main/resources/application.properties:4)), Vite dev and preview hosts are `127.0.0.1` ([`vite.config.ts:8`](frontend/vite.config.ts:8)). No `0.0.0.0` anywhere in scope.
- Secrets: none hardcoded. The Postgres profile reads `DB_USERNAME` and `DB_PASSWORD` from the environment, and `.env*` files are git-ignored. The H2 `sa` account with an empty password is in-memory and bound to loopback.
- Queries: no string-built SQL. Repositories use derived queries or bound parameters, and the catalogue search uses Criteria with LIKE escaping ([`BookSpecifications.java`](backend/src/main/java/com/bookworm/catalog/BookSpecifications.java)).
- Input validation: every request body DTO has Bean Validation, and query parameters on the catalogue and shipping routes are validated. Unknown JSON fields are rejected. Quantity is 1 to 10 in the DTO, the schema and the service clamp. Gift points are `@Min(0)` and capped by balance and payable amount.
- Errors: `GlobalExceptionHandler` returns the `Error` shape only, with `include-stacktrace`, `include-message` and `include-exception` set to `never`.
- Card data: `PaymentRequest.toString` is overridden, nothing logs the instrument, and the `Payment` entity and table hold only the masked value (a test checks this). `MockPaymentGateway` logs method, approval and reference only. Responses carry the masked value only.
- CORS: only `http://127.0.0.1:5173` and `http://localhost:5173`, specific methods and headers, no wildcards ([`WebConfig.java:36-41`](backend/src/main/java/com/bookworm/config/WebConfig.java:36)).
- Passwords and tokens: BCrypt hashing, a dummy-hash comparison for unknown emails, 256-bit random tokens stored as SHA-256 hashes, an 8 hour expiry that is enforced on every resolve, and logout revokes the token.
- Ownership: orders, payments, shipments, addresses and buy-again use `findByIdAndMemberId`, and a payment is read only after the order is confirmed to be the member's. The cart and wishlist are always scoped to the authenticated member. Cross-member access returns 404 (a test covers this).
- Authorization: all current non-public routes require a registered member through `@CurrentMember`. Guests get 401 on cart, orders, wishlist, writers, addresses, reviews and gift points.
- Pricing rules: tax is 12% half-up, delivery is free from 300 and 40 below it, the coupon discount for PERCENT and FLAT is capped at the subtotal and respects `min_order`, `active` and `expires_on`, gift points are capped at min(balance, payable) and are whole points, and the total is never below 0 ([`PricingService.java`](backend/src/main/java/com/bookworm/cart/PricingService.java)). Totals are always recomputed on the server.
- Gift points: deducted on payment success under a member row lock, with a re-check of the balance, and restored on cancel when a SUCCESS payment existed.
- Cancel and return gates: cancel needs `CONFIRMED` and `now < cancelDeadline`, otherwise 409. Return needs `DELIVERED`, otherwise 409. Sequential double cancel returns 409.
- Reviews: text 1 to 100 characters and stars 1 to 5 in the DTO, the schema CHECK and the form (`maxLength` plus slice).
- Frontend XSS and redirects: no `dangerouslySetInnerHTML`, `innerHTML`, `eval` or `document.write` anywhere in `frontend/src`. All dynamic values render as React text. Query strings use `encodeURIComponent`. The login redirect accepts only same-origin paths and rejects `//` ([`LoginPage.tsx:8-12`](frontend/src/pages/LoginPage.tsx:8)).
- Token storage: held in memory and `sessionStorage` only, never `localStorage` ([`client.ts`](frontend/src/api/client.ts)). No `console.*` calls in `frontend/src`.
- Card form: values live in component state only, `autoComplete="off"`, CVV uses a password input, and the form is cleared after submit.
- Guest restrictions in the UI: cart, orders, wishlist, writers, reviews and follow all route a guest to login.
- Accessibility basics: form fields have labels, a skip link exists, the breadcrumb is a labelled `nav`, the payment tabs have roles and arrow key support, and the quantity stepper has aria labels.
- Dependencies: `npm audit --omit=dev` reports 0 vulnerabilities. I did not audit the Maven dependencies.

## Not covered

- I did not run the backend or frontend test suites, and none of the races above were reproduced.
- I did not run a Maven dependency audit.
- I did not review `global.scss`, the wireframes in `bob-inputs/`, or the test files other than `OrderPaymentApiTest.java` and the recommendation assertions in `CatalogApiTest.java`.

---

## Resolution (orchestrator)

| ID | Status | What changed |
|----|--------|--------------|
| C1 | Fixed | `OrderRepository.findByIdAndMemberIdForUpdate` takes a row lock. `cancel`, `modifyAddress`, `requestReturn` and `pay` use it and re-check the status after the lock. Test: `OrderConcurrencyTest.simultaneousCancelsRestoreGiftPointsExactlyOnce`. |
| H1 | Fixed | `refundOrder` calls the atomic `BookRepository.removeCopiesSold`. Tests: `cancellingAPaidOrderGivesTheSoldCopiesBack`, `aDeclinedPaymentDoesNotChangeTheCounter`. |
| H2 | Fixed | Same order lock in `pay`. Test: `simultaneousPaymentsChargeTheOrderOnlyOnce` (one 201, the rest 409, one payment row, points deducted once). |
| H3 | Fixed | `PaymentPage` stays on the page for a `FAILED` payment. `ConfirmationPage` redirects an unpaid order back to payment. Four new frontend tests. |
| M2 | Fixed | Atomic `BookRepository.addCopiesSold`. |
| M8 | Fixed | CHECK constraints for gift points, copies sold, order total, order item quantity and payment amount. |
| L3 | Fixed | Integrity violations log the class name only. |
| L5 | Partly fixed | The `q` description in the spec now matches the code. Other spec drift is listed below. |
| L6 | Fixed | Dead 401 branch for `/books/home` removed. |
| L8 | Partly fixed | Valid section ids, real review placeholder. Roving focus in the user menu and star group is not done. |
| L9 | Fixed | A declined payment clears only the CVV. |
| M1, M3, M4, M5, M6, M7 | Accepted for the demo | See "Known limitations" in the root README. |
| L1, L2, L4, L7, L10 | Accepted for the demo | The generated demo password log line is documented, and `BOOKWORM_DEMO_PASSWORD` avoids it. |
