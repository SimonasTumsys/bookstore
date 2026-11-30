# Book Worm e-bookstore

A full-stack demo of an online bookstore. A customer can browse, search, review, add to cart, check out with a coupon and gift points, pay through a mock gateway, and then cancel or return the order.

- **Backend:** Spring Boot 4.2, Java 21, Maven, JPA. In-memory H2 by default, PostgreSQL through a profile. See [`backend/README.md`](backend/README.md).
- **Frontend:** React 19, TypeScript, IBM Carbon, Vite. See [`frontend/README.md`](frontend/README.md).
- **API contract:** [`api/openapi.yaml`](api/openapi.yaml), 43 operations under `/api/v1`.
- **Rules and data model:** [`docs/data-model.md`](docs/data-model.md).

No Docker and no database install are needed. You need JDK 21, Maven 3.9 or newer, and Node 22 or newer.

## Run it locally

Two terminals.

```bash
# Terminal 1: backend on http://127.0.0.1:8080
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home   # macOS example, use any JDK 21
export BOOKWORM_DEMO_PASSWORD='choose-a-password'                              # at least 8 characters
cd backend
mvn clean install        # builds and runs the 63 tests
mvn spring-boot:run
```

```bash
# Terminal 2: frontend on http://127.0.0.1:5173
cd frontend
npm install
npm run dev
```

Open <http://127.0.0.1:5173> and log in as `demo@bookworm.example` with the password you chose. If you leave `BOOKWORM_DEMO_PASSWORD` unset, the backend generates one and logs it once as `event=demo_credentials`.

Swagger UI: <http://127.0.0.1:8080/swagger-ui.html>.

## Try the main flow

1. Log in and open **Joy of Minimalism**. Click **Add to Cart**, then add **The Path to Success**.
2. Open the cart (top right). Tick **Use Saved Address**, or fill the form.
3. Enter coupon `WELCOME100` (flat ₹100 off, minimum order ₹300) or `READ10` (10 percent off). Redeem some of your 500 gift points.
4. **Pay Now**. Use any card number, a future expiry and a 3 digit CVV. A card number ending in `0000` is declined, which is the way to see a failed payment.
5. The confirmation page lists the books. **My Orders** shows the order with a **Cancel order** button for 48 hours. Cancelling refunds the payment and gives the gift points back.

## Tests and checks

| Check | Command | Result |
|---|---|---|
| Backend tests | `cd backend && mvn clean install` | 63 tests pass |
| Frontend tests | `cd frontend && npm test -- --run` | 30 tests pass |
| Frontend types and lint | `npm run typecheck && npm run lint` | clean |
| Frontend build | `npm run build` | passes |
| Dependency audit | `npm audit` | 0 vulnerabilities |
| OpenAPI lint | `npx @redocly/cli lint api/openapi.yaml --config api/redocly.yaml` | valid |

## PostgreSQL

Install PostgreSQL yourself, create a database and user, then run with the `postgres` profile and credentials from the environment. Details are in [`backend/README.md`](backend/README.md).

## How it was built

An orchestrator agent planned the work and split it between a frontend builder agent and a code review agent. A backend builder agent was tried first and kept failing, so the orchestrator built the backend itself in small verified chunks. See [`docs/AGENTS.md`](docs/AGENTS.md). The review findings and what was done about them are in [`docs/review-report.md`](docs/review-report.md).

## Known limitations

These come from the code review and are accepted for a demo.

- **Returns stop at `RETURN_REQUESTED`.** Nothing moves an order to `SHIPPED`, `DELIVERED` or `RETURNED`, so there is no refund path for returns. Only the seeded order is `DELIVERED`.
- **Pending orders pile up.** Each **Pay Now** creates a new `PENDING_PAYMENT` order and orders never expire. Paying an older pending order clears the current cart.
- **No rate limits.** Guest sessions, failed payment attempts, reviews per member and login attempts per IP are not limited. The login lockout is keyed by e-mail only.
- **Reviews are unrestricted.** A member can review any book any number of times.
- **No security headers or CSP.** The demo runs on loopback only.
- **The 48 hour cancel window starts at checkout,** not at payment.
- **Accessibility gaps.** The user menu and the star selector have no arrow key navigation.
- **Test generation.** The tests were written by the Bob agents. They were not produced with an ICA Agent. The slides ask for ICA, so run it against `api/openapi.yaml` if that is a hard requirement.
- **Spec drift.** A few operations in `api/openapi.yaml` omit the 401 response the backend returns, and `frontend/src/api/types.ts` is hand written.
