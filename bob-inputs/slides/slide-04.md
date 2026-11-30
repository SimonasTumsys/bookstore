<!-- Slide 4: Architecture -->

# Architecture

Image: ../wireframes/00-architecture-diagram.jpg

Domains shown in the diagram (see requirements.md section 2 for detail):
- Member: Guest/Registered Users, Login & Logout, Role & Entitlement
- Store: Create Stores, Create Catalogs, Create Store Policies
- Catalog: Browse Catalog by Entitlement, Browse Products by Category & Brand, Recommended Products based on Order History (Up Sale & Cross Sale Products)
- Order: Create/Modify Order, Order Checkout, Confirm/Cancel/Return Order, Order History, Redeem Gift points/Coupons
- Payment: Payment processing using Gateway, Refund processing, Payment Confirmation (Gift & Wallet)
- Shipping: Shipping Rate Calculation, Approximate Delivery Time, Return Shipment

Flow: Registered User / Guest User -> User Login -> Home Page -> Browse -> Add to Cart -> Payment Processing -> Shipment
