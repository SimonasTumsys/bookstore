# Bob inputs

Slide content from `slide-reference/AI Specialist - Cloud FullStack - Capstone instructions.pptx.pptx`, split into small pieces so Bob doesn't hit the image-size limit.

```
bob-inputs/
├── README.md          this file
├── requirements.md    consolidated requirements, entities, deliverables, open questions
├── slides/            slide-01.md … slide-12.md, plain text, one per slide
└── wireframes/        JPEGs, max 1280px wide, 110–200 KB each (1.1 MB total)
    ├── 00-architecture-diagram.jpg        slide 4
    ├── 01-landing-page.jpg                slide 5
    ├── 02-catalogue-page.jpg              slide 6
    ├── 03-product-detail-page.jpg         slide 7
    ├── 04-cart-address-checkout.jpg       slide 8
    ├── 05-payment-screen.jpg              slide 9
    └── 06-purchase-confirmation.jpg       slide 10
```

## Suggested way to use it with Bob

1. Give Bob `requirements.md` first, as text only, with no images. The decisions in section 7 are already made (backend and UI, in-memory H2 with no Docker, gift points included).
2. Attach **one or two wireframes per message**, not all seven at once. Start with `01-landing-page.jpg` and `02-catalogue-page.jpg`.
3. Ask for the OpenAPI spec, then add the cart, checkout and payment wireframes. Then generate the Spring Boot backend, then the UI.

## Important: remove the large files from Bob's workspace

If Bob scans the whole folder, it will still find the original 9.4 MB `.pptx` and the unpacked `.bob/tmp/` copy (full-size PNGs of up to 1.7 MB each). These are the most likely cause of the failure. Move the `.pptx` out of the project folder, or exclude it. If you keep working with Bob in this folder, delete `.bob/tmp/` as well.
