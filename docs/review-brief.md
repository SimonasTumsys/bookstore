# Code review brief

You are the **code review agent** for the Book Worm e-bookstore. Review only. Do not edit any file except the report you write.

## Scope
- `backend/` Spring Boot 4.2 / Java 21 (`backend/src/main/java/com/bookworm/**`, `pom.xml`, `application*.properties`, `schema.sql`)
- `frontend/src/**`, `frontend/package.json`, `frontend/vite.config.ts`
- Contract: `api/openapi.yaml`, rules in `docs/data-model.md`

## What to check
1. **Security rules (mandatory):** no `0.0.0.0` binding, no hardcoded secrets, parameterized queries only, input validation on every request DTO, generic error responses with no stack traces, no sensitive data (card numbers, CVV, tokens, passwords) in logs or responses, CORS limited to localhost, password hashing, token expiry, authorization on every non-public route, ownership checks (a member must never read or change another member's cart, order, address or payment).
2. **Correctness of business rules** in `docs/data-model.md`: totals (12% tax, free delivery from 300), coupons, gift points, 48 hour cancel window, return only when DELIVERED, refunds restoring gift points, `copiesSold` bookkeeping on pay and cancel, review limit 100 characters and 1 to 5 stars.
3. **Concurrency and data integrity:** double submit of payment, double cancel, negative or oversized quantities, stock or points going negative.
4. **Frontend:** XSS (any `dangerouslySetInnerHTML`, unsafe URLs), open redirects, tokens kept only in `sessionStorage`, card data never stored or logged, guest restrictions, accessibility basics (labels, roles, keyboard).
5. **Contract drift** between `api/openapi.yaml`, the backend and `frontend/src/api/types.ts`.

## Known issue to confirm
Paying then cancelling an order leaves `copiesSold` increased. Check whether cancel (and refund) should reverse it.

## Output
Write `docs/review-report.md` with findings grouped as **Critical / High / Medium / Low**. For each: file and line, what is wrong, why it matters, and a concrete suggested fix. End with a short list of things that were checked and are fine. Be concrete and skip generic advice.
