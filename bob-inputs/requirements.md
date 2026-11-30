# Book Worm e-bookstore: requirements for Bob

Source: "AI Specialist - Cloud FullStack - Capstone instructions" (12 slides).
Items marked **[wireframe]** come from the wireframe images and are not written in the slide text.
Items marked **[inferred]** are my reading, not stated anywhere. Please check them.

Wireframes are in `wireframes/`. The file for slide N is numbered N-4, so slide 5 is `01-…` and slide 10 is `06-…`.

---

## 1. Goal

Build a **full-stack** demo for an online bookstore ("Book Worm") where a customer can browse, select and buy books: a **Spring Boot backend** and a **web UI** that matches the wireframes. Slide 2 frames the work as the backend and slide 11 adds the UI ("AI augmentation on UI: vibe coding"). Both are in scope (decision D1).

This is a **demo**. Values such as totals do not need to match across wireframes, and in-memory data is fine.

## 2. Technology (as stated in the slides)

| Area | Requirement | Slide |
|---|---|---|
| Backend | Spring Boot (Java). Java version to be specified (suggest Java 17 or 21) | 12 |
| UI | Web app built to match the wireframes. **React** is suggested, since slide 11 mentions test generation "for React". The wireframes use a dark theme with IBM Plex type and blue buttons, which looks like IBM Carbon (`@carbon/react`). Both are **[inferred]**, so change them if you prefer | 11 |
| Build | Maven (`mvn clean install`, `mvn spring-boot:run`) | 12 |
| Database | **PostgreSQL-compatible schema**, **no Docker**. The default profile uses an **in-memory H2 database in PostgreSQL mode** (`jdbc:h2:mem:bookworm;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1`) so the demo runs with no install. A `postgres` profile points at a locally installed PostgreSQL via `application.properties` (connection, port, app name). Avoid H2-only or PostgreSQL-only SQL so both profiles work (decision D2) | 11, 12 |
| API contract | OpenAPI spec generated first, then code generated from it | 11, 12 |
| API testing | Insomnia or browser. GET, POST, PUT and DELETE endpoints | 12 |
| Test generation | ICA Agent (Test Scenario Generator, API Testcase generator, etc.) | 11 |
| Deployment | Run locally. Optionally deploy to AWS ROSA or IBM ROKS | 11 |
| Source control | Feature branch `feature/api-implementation`, PR with API documentation | 12 |

Currency is **INR (₹)**. **[wireframe]**

## 3. Domain modules (architecture, slide 4)

| Module | Capabilities |
|---|---|
| **Member** | Guest and registered users, login and logout, role and entitlement |
| **Store** | Create stores, create catalogs, create store policies |
| **Catalog** | Browse catalog by entitlement. Browse products by category and brand. Recommended products based on order history, including up-sell and cross-sell |
| **Order** | Create and modify order. Checkout. Confirm, cancel and return order. Order history. Redeem gift points and coupons |
| **Payment** | Payment via gateway, refund processing, payment confirmation, gift and wallet |
| **Shipping** | Shipping rate calculation, approximate delivery time, return shipment |

Flow: User (guest or registered) → Login → Home → Browse → Add to Cart → Payment Processing → Shipment.

## 4. Functional requirements

Step numbers refer to the customer journey table on slide 3. The table has no step 4.

### 4.1 Authentication and members (steps 1–2)
- **FR-1** A user can log in as a registered user. A guest user can also reach the home page. (slides 3, 4)
- **FR-2** Users can log out. Role and entitlement determine what a user can see and do. (slide 4)
- **FR-3** After login, a registered user can see their **order history** with a **"Buy It Again"** feature. (slides 3, 6)
- **FR-4** The system **recommends items based on order history**. (slides 3, 7)
- **FR-5** Top navigation has **My Orders**, **My Wishlist**, **My Writers**, a cart icon with an item-count badge, and a user/profile icon. **[wireframe]**

### 4.2 Browsing and catalogue (steps 3, 5–7)
- **FR-6** The catalogue can be browsed by **category**. The sidebar lists All, Romance, Mystery, Science Fiction, Fantasy, Historical, Biography, Self-help, Memoir, Travel, Cooking, Children's, Young Adult, Comics & Graphic Novels, Poetry, Drama, Science, Philosophy, Religion, Language Learning. **[wireframe]**
- **FR-7** The catalogue can be browsed by **brand**. (slides 3, 6) Slide 4 also says "by category & brand".
- **FR-8** The landing and catalogue page has sections for **Recommended for You**, **Bestsellers this Month** and **New Launches**. **[wireframe]**
- **FR-9** The landing and catalogue page has **search** ("Search you want to read here") and filters for **Language**, **Format** (Paperback, eBook, etc.) and **Price Range**, plus **Sort by** (default Relevance). **[wireframe]**
- **FR-10** A book card shows cover, title, author (link), short description, format, genre tags (links), price (₹) and **"Delivery by <date>"**. (slide 3 says the product is "tagged with tentative delivery date")
- **FR-11** The product detail page shows:
  - breadcrumb trail (Home / Non-Fiction / Self Help)
  - front and back cover
  - title, author, description
  - publisher (link)
  - format and genre tags
  - price and delivery date
  - **Add to Cart** and **Add to Wishlist** buttons
  - language, star rating, "copies sold" count **[wireframe]**
- **FR-12** The product detail page has an **About the writer** section with photo, name and bio. **[wireframe]**
- **FR-13** The product detail page has a **Reviews** section. A user can leave a review (text up to **100 characters**, shown as "0/100") with a **1–5 star** rating and a Submit button. Existing reviews show reviewer name, text and stars. **[wireframe]**
- **FR-14** A **Related Reads** panel lists related books. (slides 3, 6)

### 4.3 Cart (step 8)
- **FR-15** A user can **add products to the basket**. (slide 3)
- **FR-16** The cart lists each item with cover, title, author, description, format, tags, price, delivery date and a **quantity stepper (− / +)**. **[wireframe]**
- **FR-17** The cart badge shows the item count. **[wireframe]**

### 4.4 Checkout and address (step 9)
- **FR-18** The user selects or enters a **delivery address**. (slides 3, 8)
- **FR-19** The address form has a **"Use Saved Address"** checkbox and these fields: First Name, Last Name, Address, Address Line 2, e-mail, City, Pin, Phone Number (country code, default +91), State, Country (default India). **[wireframe]**
- **FR-20** A **Grand Total** panel shows: Price (n items), Tax, Delivery Charges (Free in the example), a **coupon field with Apply**, Discount and Total Amount. Example: ₹508 + ₹62 tax, ₹100 discount, ₹470 total. **[wireframe]**
- **FR-21** The user can **redeem gift points** (in scope, decision D4). (slides 3, 8, 4) The slides give no rules, so this design is **[inferred]**:
  - Each registered user has a **gift points balance**, shown on the checkout page.
  - A "Redeem gift points" control lets the user apply some or all of their points. Suggested rate is **1 point = ₹1**, capped at the order total.
  - Redeemed points show as a separate line in the Grand Total panel, next to the coupon discount.
  - The balance is reduced when the payment succeeds. It is restored if the order is cancelled or refunded.
  - Seed a demo user with a starting balance (for example 500 points).
- **FR-22** A **Pay Now** button starts payment. **[wireframe]**

### 4.5 Payment (steps 10–11)
- **FR-23** The user chooses a **payment method**. The wireframe has tabs for **Credit Card, Debit Card, UPI, Wallet**. The slide says "e.g., Credit card, Debit card". (slides 3, 9)
- **FR-24** The card form has Card Number, Name on Card, CVV and Date of Expiry (MM/YYYY), and shows the **Payable Amount**. **[wireframe]**
- **FR-25** The user completes payment and the system records a **payment confirmation**. (slides 3, 9)
- **FR-26** Payment is processed through a **gateway**, with **refund processing** and wallet/gift support. (slide 4) **[inferred]** Mock or stub the gateway.

### 4.6 Confirmation and order lifecycle (step 12)
- **FR-27** After payment, show a **purchase success message** with the purchased books (cover, title, author, format, price, delivery date) and a **Continue your Shopping** button. (slides 3, 10)
- **FR-28** An order can be **cancelled within 48 hours** of purchase. (slide 3)
- **FR-29** The Order module also covers modify order, confirm order, return order and return shipment. (slide 4)

### 4.7 Shipping
- **FR-30** The system calculates shipping rates and an **approximate delivery time**, shown as "Delivery by <date>" on each book. (slide 4)

### 4.8 Demo constraints (from your answers)
- **NFR-1** **No Docker.** Everything runs with only a JDK, Maven and Node.
- **NFR-2** The backend starts with the in-memory H2 database by default. Because that data is lost on every restart, the app must **seed demo data on startup**: the 9 books from the wireframes with their authors, publishers and categories, one registered demo user with an address and gift points, a couple of coupons, and a sample past order so "My Orders" and "Buy It Again" show something.
- **NFR-3** **Totals need not match** across the wireframes. The backend calculates totals (items + tax − coupon − gift points) from the cart and the payment screen shows that calculated value.
- **NFR-4** Payment is a **mock gateway**. No real card data is processed or stored.
- **NFR-5** Book covers are not separate files in the deck, only pixels inside the wireframes. Use generated placeholder covers, or crop them from `wireframes/`.
- **NFR-6** Expose the OpenAPI spec and Swagger UI so the endpoints can be tested without Insomnia.

## 5. Data entities (slide 12 says to identify these; not specified in the slides)

**[inferred]** from the wireframes and architecture. Slide 11 says the data model is a **manual** step, so treat this as a starting point.

- **User / Member**: credentials, role, entitlement, guest vs registered
- **Address**: saved addresses per user (FR-19)
- **Book / Product**: title, description, format, language, price, cover images, publisher, tags, copies sold, rating
- **Author / Writer**: name, bio, photo (users can follow "My Writers")
- **Category** and **Brand/Publisher**
- **Review**: user, book, text (≤100 chars), stars
- **Wishlist**
- **Cart / CartItem**: quantity
- **Order / OrderItem**: status, totals, tax, discount, delivery date, cancel deadline (48 h)
- **Payment**: method (credit/debit/UPI/wallet), amount, status
- **Coupon** and **GiftPoints**
- **Shipment**: rate, estimated delivery

## 6. Deliverables (slides 11–12)

1. OpenAPI specification
2. Spring Boot project (controllers, services, repositories, entities)
3. Web UI matching the wireframes, calling the backend API
4. PostgreSQL-compatible schema, seed data, and `application.properties` with an in-memory H2 default profile and a `postgres` profile
5. Test cases generated with an ICA Agent
6. Application running locally. Cloud deployment is optional
7. PR on the user's personal GitHub from `feature/api-implementation`, with API documentation, with the manager given access
8. A video walkthrough of the steps, for manager review

## 7. Decisions and notes

### Decisions made
- **D1. Scope is backend and UI.** Slide 2 says backend and slide 11 says UI. Both are in scope.
- **D2. Database is PostgreSQL-compatible, with no Docker.** Slides 11 and 12 (step 6) say PostgreSQL, but slide 12 (step 4) says "MySQL/H2". The default is in-memory H2 in PostgreSQL mode. A `postgres` profile is available for a local PostgreSQL install. See section 2.
- **D3. Totals may differ between screens.** The cart wireframe shows ₹470 and the payment wireframe shows ₹580. The demo will show whatever the backend calculates, so this is not a requirement.
- **D4. Gift points are in scope**, along with coupons. See FR-21 and FR-20.

### Notes on the slides (no action needed)
- **Maven command.** Slide 12 writes `./mvn`, which only works if there is a `mvn` file in the project root. Use `mvn` or `./mvnw`.
- **Slide 7 text.** The text says "Shopping Cart", but the image is the product detail page. The cart is on slide 8.
- **Missing step 4.** The slide 3 journey table jumps from step 3 to step 5.
- **Brand.** The slides mention browsing by brand, but the wireframes show only categories and publisher links. Treat **brand = publisher** unless you say otherwise.
