# Pull request: Book Worm API implementation

Branch: `feature/api-implementation` into `main`

## Summary

Implements the Book Worm e-bookstore: a Spring Boot REST API built from an OpenAPI spec, and a React web UI that follows the wireframes. Everything runs locally with no Docker. The default database is in-memory H2 in PostgreSQL mode, and a `postgres` profile points at a local PostgreSQL.

## What is in this PR

- `api/openapi.yaml`: the contract, 43 operations.
- `backend/`: controllers, services, repositories, entities, mock payment gateway, seed data, 63 tests.
- `frontend/`: React, TypeScript and Carbon UI for all six wireframes, 30 tests.
- `docs/`: data model and business rules, agent notes, code review brief and report.

## API documentation

Base URL `http://127.0.0.1:8080/api/v1`. Interactive docs at `/swagger-ui.html`, raw spec at `/v3/api-docs`. Everything except the public routes needs `Authorization: Bearer <token>`.

| Area | Operations |
|---|---|
| Auth | `POST /auth/login`, `POST /auth/guest`, `POST /auth/logout` |
| Member | `GET /members/me`, `GET /members/me/gift-points`, addresses (list, add, update, delete), wishlist (list, `PUT`/`DELETE` by book), writers (list, `PUT`/`DELETE` by author) |
| Catalogue | `GET /categories`, `GET /publishers`, `GET /books` (search, category, publisher, language, format, price range, sort, paging), `GET /books/home`, `GET /books/{id}`, `GET /books/{id}/related`, `GET`/`POST /books/{id}/reviews`, `GET /authors/{id}` |
| Cart | `GET`/`DELETE /cart`, `POST /cart/items`, `PUT`/`DELETE /cart/items/{bookId}`, `PUT`/`DELETE /cart/coupon`, `PUT /cart/gift-points` |
| Orders | `GET`/`POST /orders`, `GET /orders/{id}`, `PUT /orders/{id}` (change the delivery address), `POST /orders/{id}/cancel`, `/return`, `/buy-again` |
| Payment | `POST /orders/{id}/payments`, `GET /orders/{id}/payments/{paymentId}` |
| Shipping | `GET /orders/{id}/shipment`, `GET /shipping/estimate` |

The table is a summary. [`api/openapi.yaml`](../api/openapi.yaml) is the source of truth.

Errors always have the shape `{ "code", "message", "fieldErrors"? }`. No stack traces or internal details are returned.

### Business rules

- Tax is 12 percent. Delivery is free from a subtotal of ₹300, otherwise ₹40.
- Coupons: `WELCOME100` (flat ₹100, minimum ₹300) and `READ10` (10 percent).
- 1 gift point is worth ₹1, capped by the balance and the payable amount. Points are spent when payment succeeds and restored on cancel.
- "Delivery by" is 5 days for print books and 1 day for eBooks.
- An order can be cancelled for 48 hours, while it is `CONFIRMED`. A return needs status `DELIVERED`.
- The mock gateway declines card numbers ending in `0000`. Only a masked value is stored.

## Security

- Binds to `127.0.0.1` only. CORS allows only `localhost:5173` and `127.0.0.1:5173`.
- No hardcoded secrets. The demo password comes from `BOOKWORM_DEMO_PASSWORD` or is generated.
- BCrypt passwords, 256-bit random tokens stored as SHA-256 hashes, 8 hour expiry, login lockout.
- Bean Validation on every request body, parameterized queries only, generic error responses.
- Card number, CVV and expiry are never stored or logged.
- Every order, payment, address and cart read is scoped to the signed-in member.

## Code review

A read-only reviewer agent found 1 Critical, 3 High, 8 Medium and 10 Low issues ([`docs/review-report.md`](review-report.md)). Fixed in this PR, each with a test:

- **C1** A concurrent double cancel could restore gift points more than once. Order rows are now locked for every state change.
- **H1** `copiesSold` was not reversed on cancel.
- **H2** Two simultaneous payments could both reach the gateway.
- **H3** A declined card led to a "purchase successful" page.
- Also: atomic `copiesSold` updates, database CHECK constraints, a card form that keeps its values after a decline.

The rest are listed as known limitations in the root [`README.md`](../README.md).

## How to test

```bash
cd backend && mvn clean install     # 63 tests
cd frontend && npm install && npm test -- --run && npm run build   # 30 tests
```

Then run both servers as described in the root README and follow the "Try the main flow" steps.

## Checks run

| Check | Result |
|---|---|
| `mvn clean install` | 63 tests, 0 failures |
| `npm run typecheck`, `npm run lint`, `npm run build` | clean |
| `npm test -- --run` | 30 passed |
| `npm audit` | 0 vulnerabilities |
| Redocly lint of the spec | valid |
| Manual end-to-end purchase and cancel through the Vite proxy | passed, no card data in logs |

## Not done

- Tests were written by Bob, not generated with an ICA Agent.
- No cloud deployment (optional in the brief).
- The video walkthrough is a manual step.
- The Medium and Low findings listed in the root README.

## Screenshots

[`docs/screenshots/home.png`](screenshots/home.png), [`docs/screenshots/detail.png`](screenshots/detail.png)
