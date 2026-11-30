# Book Worm backend

Spring Boot 4.2 REST API for the Book Worm e-bookstore demo. The contract is [`../api/openapi.yaml`](../api/openapi.yaml)
(43 operations under `/api/v1`) and the data model and business rules are in [`../docs/data-model.md`](../docs/data-model.md).

## Requirements

- JDK 21
- Maven 3.9 or newer
- No Docker and no database install. The default profile uses an in-memory H2 database in PostgreSQL mode.

If your default `java` is not 21, point Maven at a JDK 21 for every command:

```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home   # macOS example
```

## Build, test, run

```bash
cd backend
mvn clean install        # builds and runs the 63 tests
mvn spring-boot:run      # starts on http://127.0.0.1:8080
```

The server binds to `127.0.0.1` only. Swagger UI is at <http://127.0.0.1:8080/swagger-ui.html> and the generated spec
is at <http://127.0.0.1:8080/v3/api-docs>.

## Demo user and password

Demo member: `demo@bookworm.example` (Asha Rao, 500 gift points, one saved address in Bengaluru).

The password is never hardcoded:

- Set `BOOKWORM_DEMO_PASSWORD` (at least 8 characters) before starting to choose it, or
- leave it unset and the app generates a random password and logs it once at startup:

```bash
mvn spring-boot:run | grep demo_credentials
# event=demo_credentials email=demo@bookworm.example generatedPassword=...
```

The in-memory database is recreated on every start, and the seeder runs each time: 9 books with their authors,
publishers, categories and tags, reviews, two coupons, the demo member and one delivered sample order (so My Orders,
Buy It Again and Recommended for You have data).

Coupons: `WELCOME100` (flat 100 off, minimum order 300) and `READ10` (10 percent off).

## Trying the API

1. Open Swagger UI, call `POST /auth/login`, copy the `token`, click **Authorize** and paste it.
2. Or with curl:

```bash
B=http://127.0.0.1:8080/api/v1
TOKEN=$(curl -s -X POST $B/auth/login -H 'Content-Type: application/json' \
  -d "{\"email\":\"demo@bookworm.example\",\"password\":\"$BOOKWORM_DEMO_PASSWORD\"}" | jq -r .token)
curl -s $B/books/home -H "Authorization: Bearer $TOKEN"
```

Guests (`POST /auth/guest`) can browse the catalogue. Cart, orders, wishlist and writers need the registered user.

### Mock payment gateway

No real payment happens and card data is never stored or logged (only the masked form `XXXX-XXXX-XXXX-1234`).

| Input | Result |
|---|---|
| Card number ending in `0000` | Payment `FAILED` (HTTP 201), order stays `PENDING_PAYMENT` |
| Any other well-formed card, for example `4111-1111-1111-4242` with a future expiry | `SUCCESS`, order `CONFIRMED` |
| UPI id such as `asha@okbank` | `SUCCESS` |
| Wallet id | `SUCCESS` |

A confirmed order can be cancelled for 48 hours after purchase (`POST /orders/{id}/cancel`): the payment is refunded and
redeemed gift points are restored.

## Business rules in one place

Tax 12 percent. Delivery is free from 300, otherwise 40. Coupon discount is capped at the subtotal. One gift point is
worth 1 INR, capped by the balance and the payable amount. Total = items + tax + delivery - coupon - gift points.
Delivery date is today + 5 days (paperback, hardcover) or +1 day (eBook). Details: `docs/data-model.md`.

## Using a local PostgreSQL (no Docker)

1. Install PostgreSQL from your package manager (for example `brew install postgresql@17`) and start it.
2. Create the database and a user:

```bash
createdb bookworm
psql bookworm -c "CREATE USER bookworm WITH PASSWORD '<choose-a-password>'; GRANT ALL ON SCHEMA public TO bookworm;"
```

3. Run with the `postgres` profile. Credentials come from the environment, nothing is stored in the repo:

```bash
export DB_USERNAME=bookworm
export DB_PASSWORD='<the password you chose>'
# optional, default is jdbc:postgresql://localhost:5432/bookworm
export DB_URL=jdbc:postgresql://localhost:5432/bookworm
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

`schema.sql` is plain SQL that runs on both H2 (PostgreSQL mode) and PostgreSQL. The seeder only loads data into an
empty database, so restarts against PostgreSQL keep your data. The demo password is generated and logged only when a new
database is seeded.

## Layout

```
com.bookworm
  config/    CORS (127.0.0.1:5173 and localhost:5173 only), /api/v1 prefix, Clock, BCrypt
  security/  token filter, @CurrentMember argument resolver, token service, login throttling
  member/    login, guest, logout, profile, addresses, wishlist, followed writers
  catalog/   categories, search, home sections, detail, related, reviews, authors
  cart/      cart, coupons, gift points, PricingService
  order/     checkout, cancel, return, modify, buy again
  payment/   PaymentGateway interface, MockPaymentGateway, PaymentService
  shipping/  delivery estimate, shipment
  domain/    JPA entities and enums
  seed/      DataSeeder
  exception/ ApiException, GlobalExceptionHandler (Error schema, no stack traces)
```

## Security notes

- Opaque random bearer tokens (32 bytes from `SecureRandom`), only a SHA-256 hash is stored, 8 hour expiry.
- Passwords use BCrypt. Login failures return one generic message. Five failures per email in five minutes lock that
  email for the window (in memory, demo-grade).
- Every order, address, cart, wishlist and follow query is scoped to the signed-in member. Other members' resources
  return 404.
- Input is validated with Bean Validation, queries use Spring Data or the criteria API with bound parameters, unknown
  JSON properties are rejected and responses never include stack traces.
- Gift points are changed under a row lock so two parallel payments cannot spend the same points.
