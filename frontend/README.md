# Book Worm frontend

React 19 and TypeScript web UI for the Book Worm e-bookstore, built with IBM Carbon (`@carbon/react`) and Vite. It follows the wireframes in [`../bob-inputs/wireframes`](../bob-inputs/wireframes) and calls the backend through [`../api/openapi.yaml`](../api/openapi.yaml).

## Requirements

- Node 22 or newer (developed on Node 26) and npm
- The backend running on `127.0.0.1:8080` (see [`../backend/README.md`](../backend/README.md))

## Run

```bash
cd frontend
npm install
npm run dev          # http://127.0.0.1:5173
```

The dev server binds to `127.0.0.1` only and proxies `/api` to `http://127.0.0.1:8080`, so the browser makes same-origin calls and no CORS setup is needed.

Log in with `demo@bookworm.example` and the password you set in `BOOKWORM_DEMO_PASSWORD` for the backend (or the generated one from the backend log). Without logging in you browse as a guest: you can see the catalogue and book pages, and any other action sends you to the login page.

## Scripts

| Command | What it does |
|---|---|
| `npm run dev` | Vite dev server on 127.0.0.1:5173 |
| `npm run build` | Type check, then production build into `dist/` |
| `npm run preview` | Serve the build on 127.0.0.1:4173 |
| `npm run typecheck` | `tsc --noEmit` |
| `npm run lint` | ESLint |
| `npm test -- --run` | Vitest (30 tests) |

## Screens

| Route | Wireframe | Page |
|---|---|---|
| `/` | 01, 02 | Catalogue: sidebar, search, filters, Recommended, Bestsellers, New Launches, Buy It Again |
| `/books/:id` | 03 | Book detail: covers, buy buttons, writer, reviews (0/100), Related Reads |
| `/cart` | 04 | Cart, quantity stepper, address form, Grand Total with coupon and gift points |
| `/orders/:id/payment` | 05 | Credit card, debit card, UPI and wallet tabs |
| `/orders/:id/confirmation` | 06 | Purchase success |
| `/orders` | | My Orders with cancel, return and Buy It Again |
| `/wishlist`, `/writers` | | My Wishlist, My Writers |
| `/login` | | Log in or continue as guest |

## Layout

```
src/
  api/          fetch client, endpoint functions, types that mirror the OpenAPI schemas
  components/   BookCard, CartTotals, AddressForm, PaymentForm, ReviewForm, FilterBar, Header, ...
  context/      AuthProvider (session, guest, login) and CartProvider
  hooks/        useAsync, useDebouncedValue
  pages/        one file per route
  utils/        formatting, validation, filter and address defaults
  test/         test setup and page level tests
public/covers/  book covers cropped from the wireframes
```

## Security notes

- The session token lives in memory and `sessionStorage`, never `localStorage`.
- Card data exists only in the payment form state. The CVV is cleared on submit and nothing is logged or stored.
- Every value from the API is rendered as React text. There is no `dangerouslySetInnerHTML`.
- The login redirect only accepts same-origin paths.
- Client side validation mirrors the OpenAPI patterns, and the server validates again.
- `npm audit` reports 0 vulnerabilities. TypeScript is pinned to 6.x because `typescript-eslint` does not support 7 yet.
