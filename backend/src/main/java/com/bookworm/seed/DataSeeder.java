package com.bookworm.seed;

import com.bookworm.domain.Address;
import com.bookworm.domain.Author;
import com.bookworm.domain.Book;
import com.bookworm.domain.BookFormat;
import com.bookworm.domain.Category;
import com.bookworm.domain.Coupon;
import com.bookworm.domain.CouponType;
import com.bookworm.domain.Member;
import com.bookworm.domain.Order;
import com.bookworm.domain.OrderItem;
import com.bookworm.domain.OrderStatus;
import com.bookworm.domain.Payment;
import com.bookworm.domain.PaymentMethod;
import com.bookworm.domain.PaymentStatus;
import com.bookworm.domain.Shipment;
import com.bookworm.domain.ShipmentStatus;
import com.bookworm.domain.MemberType;
import com.bookworm.domain.Publisher;
import com.bookworm.domain.Review;
import com.bookworm.domain.Role;
import com.bookworm.domain.Tag;
import com.bookworm.repository.AddressRepository;
import com.bookworm.repository.AuthorRepository;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.CategoryRepository;
import com.bookworm.repository.CouponRepository;
import com.bookworm.repository.MemberRepository;
import com.bookworm.repository.OrderRepository;
import com.bookworm.repository.PaymentRepository;
import com.bookworm.repository.ShipmentRepository;
import com.bookworm.cart.PricingService;
import com.bookworm.cart.PricingService.Pricing;
import com.bookworm.repository.PublisherRepository;
import com.bookworm.repository.ReviewRepository;
import com.bookworm.repository.TagRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds demo data on startup when the database is empty (the default H2 database is in memory, so this runs on
 * every restart). See docs/data-model.md for the seed contract.
 */
@Component
@org.springframework.core.annotation.Order(1)
public class DataSeeder implements ApplicationRunner {

    public static final String DEMO_EMAIL = "demo@bookworm.example";

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final List<String> CATEGORIES = List.of("Romance", "Mystery", "Science Fiction", "Fantasy",
            "Historical", "Biography", "Self-help", "Memoir", "Travel", "Cooking", "Children's", "Young Adult",
            "Comics & Graphic Novels", "Poetry", "Drama", "Science", "Philosophy", "Religion", "Language Learning");

    private final MemberRepository members;
    private final AddressRepository addresses;
    private final AuthorRepository authors;
    private final PublisherRepository publishers;
    private final CategoryRepository categories;
    private final TagRepository tags;
    private final BookRepository books;
    private final ReviewRepository reviews;
    private final CouponRepository coupons;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final ShipmentRepository shipments;
    private final PricingService pricing;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final String configuredDemoPassword;

    public DataSeeder(MemberRepository members, AddressRepository addresses, AuthorRepository authors,
            PublisherRepository publishers, CategoryRepository categories, TagRepository tags, BookRepository books,
            ReviewRepository reviews, CouponRepository coupons, OrderRepository orders, PaymentRepository payments,
            ShipmentRepository shipments, PricingService pricing, PasswordEncoder encoder, Clock clock,
            @Value("${bookworm.demo-password:}") String configuredDemoPassword) {
        this.members = members;
        this.addresses = addresses;
        this.authors = authors;
        this.publishers = publishers;
        this.categories = categories;
        this.tags = tags;
        this.books = books;
        this.reviews = reviews;
        this.coupons = coupons;
        this.orders = orders;
        this.payments = payments;
        this.shipments = shipments;
        this.pricing = pricing;
        this.encoder = encoder;
        this.clock = clock;
        this.configuredDemoPassword = configuredDemoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (books.count() > 0) {
            return;
        }
        Map<String, Category> cat = new HashMap<>();
        for (String name : CATEGORIES) {
            cat.put(name, categories.save(new Category(name, slug(name))));
        }
        Map<String, Tag> tag = new HashMap<>();
        for (String name : List.of("Non-fiction", "Self Help", "Fiction", "Thriller", "Horror", "Love", "Drama",
                "Children")) {
            tag.put(name, tags.save(new Tag(name)));
        }
        Map<String, Publisher> pub = new HashMap<>();
        for (String name : List.of("ABC Publishers", "Northwind Press", "Lantern Books", "Harbor House")) {
            pub.put(name, publishers.save(new Publisher(name)));
        }

        LocalDate today = LocalDate.now(clock);
        Author arjun = author("Arjun Patel", "Arjun Patel writes about attention, deep work and the habits that make "
                + "focus a daily practice.", null);
        Author raj = author("Raj Patel", "Raj Patel is an educator who studies how adults keep learning throughout "
                + "their careers.", null);
        Author james = author("James Wright", "James Wright is a leadership coach who turns big goals into small, "
                + "repeatable steps.", null);
        Author adams = author("James Adams", "James Adams writes atmospheric thrillers set in quiet, haunted towns.",
                null);
        Author jessica = author("Jessica Martin", "Jessica Martin is a romance novelist known for sweeping, "
                + "emotional love stories.", null);
        Author laura = author("Laura Mitchell", "Laura Mitchell writes science fiction about first contact and "
                + "life beyond Earth.", null);
        Author daniel = author("Daniel Reed", "Daniel Reed is a writer, minimalist, and productivity coach based in "
                + "San Francisco. With a passion for intentional living, Daniel has dedicated his career to helping "
                + "individuals simplify their lives - one habit, one space, and one thought at a time. He is the "
                + "author of The Joy of Minimalism, an acclaimed guide to decluttering both physically and mentally. "
                + "His other works include Less, But Better and The Focus Reset, which have helped thousands rethink "
                + "consumerism, prioritize what truly matters, and build sustainable systems for personal growth.",
                "/covers/author-daniel-reed.jpg");
        Author clara = author("Clara Nelson", "Clara Nelson writes quiet, unsettling mysteries about houses with "
                + "secrets.", null);
        Author emily = author("Emily Parker", "Emily Parker writes and illustrates warm stories for young readers.",
                null);

        Book b1 = book("The Art of Focus", "Practical guide to mastering focus & boosting productivity every day.",
                "A practical, research-backed guide to prioritizing your life for maximum productivity.",
                BookFormat.PAPERBACK, "399", "art-of-focus", arjun, pub.get("Northwind Press"), 212, false,
                today.minusDays(120), cat, tag, List.of("Self-help"), List.of("Non-fiction", "Self Help"));
        Book b2 = book("The Art of Learning", "Master the mindset and methods for effective lifelong learning.",
                "Methods and mindsets for learning anything, at any age.", BookFormat.PAPERBACK, "259",
                "art-of-learning", raj, pub.get("Lantern Books"), 168, false, today.minusDays(100), cat, tag,
                List.of("Self-help"), List.of("Non-fiction", "Self Help"));
        Book b3 = book("The Path to Success", "A practical guide to achieving goals with clarity and confidence.",
                "Turn ambitions into plans and plans into progress with clear, practical steps.",
                BookFormat.PAPERBACK, "359", "path-to-success", james, pub.get("Harbor House"), 190, false,
                today.minusDays(90), cat, tag, List.of("Self-help"), List.of("Non-fiction", "Self Help"));
        Book b4 = book("The Midnight Hour", "Haunting tale of a man's journey & the shadows of a forgotten past.",
                "A man returns to his hometown and finds the past is not done with him.", BookFormat.PAPERBACK,
                "299", "midnight-hour", adams, pub.get("Lantern Books"), 950, true, today.minusDays(60), cat, tag,
                List.of("Mystery"), List.of("Fiction", "Thriller", "Horror"));
        Book b5 = book("Beneath the Stars", "A heartwarming tale, where two souls discover who you need.",
                "Two strangers meet under a summer sky and rewrite each other's plans.", BookFormat.HARDCOVER,
                "499", "beneath-the-stars", jessica, pub.get("Harbor House"), 915, true, today.minusDays(50), cat,
                tag, List.of("Romance", "Drama"), List.of("Fiction", "Love", "Drama"));
        Book b6 = book("The Final Frontier", "A mission to space secrets to change humanity forever.",
                "A crew sent to the edge of the solar system finds something waiting.", BookFormat.PAPERBACK, "359",
                "final-frontier", laura, pub.get("Northwind Press"), 877, true, today.minusDays(45), cat, tag,
                List.of("Science Fiction"), List.of("Fiction", "Thriller"));
        Book b7 = book("Joy of Minimalism", "Declutter your life to uncover peace, clarity, and joy.",
                "Discover how less can truly be more. In The Joy of Minimalism, Daniel Reed guides you through "
                        + "practical strategies to declutter your mind, space, and schedule. Whether you're "
                        + "overwhelmed, over-committed, or just over it, this book offers a calm, mindful approach "
                        + "to building a simpler, more fulfilling life.",
                BookFormat.PAPERBACK, "149", "joy-of-minimalism", daniel, pub.get("ABC Publishers"), 145, false,
                today.minusDays(1), cat, tag, List.of("Self-help"), List.of("Non-fiction", "Self Help"));
        b7.setDetailCoverUrl("/covers/joy-of-minimalism-large.jpg");
        b7.setBackCoverUrl("/covers/joy-of-minimalism-back.jpg");
        books.save(b7);
        Book b8 = book("The Vanishing House", "A chilling mystery unfolds within a house that disappears.",
                "A house vanishes overnight and one detective is left to explain it.", BookFormat.EBOOK, "99",
                "vanishing-house", clara, pub.get("Lantern Books"), 64, false, today.minusDays(3), cat, tag,
                List.of("Mystery"), List.of("Fiction", "Horror"));
        Book b9 = book("The Lost Kitten", "A heartwarming tale of courage, friendship, and feline adventure.",
                "A small kitten crosses a big city to find her way home.", BookFormat.HARDCOVER, "339", "lost-kitten",
                emily, pub.get("Harbor House"), 120, false, today.minusDays(5), cat, tag, List.of("Children's"),
                List.of("Fiction", "Children"));

        Member demo = new Member();
        demo.setEmail(DEMO_EMAIL);
        demo.setPasswordHash(encoder.encode(demoPassword()));
        demo.setFirstName("Asha");
        demo.setLastName("Rao");
        demo.setType(MemberType.REGISTERED);
        demo.setRole(Role.CUSTOMER);
        demo.setEntitlements("PUBLIC");
        demo.setGiftPoints(500);
        members.save(demo);

        Address home = new Address();
        home.setMember(demo);
        home.setFirstName("Asha");
        home.setLastName("Rao");
        home.setAddressLine1("12 MG Road");
        home.setAddressLine2("Indiranagar");
        home.setEmail(DEMO_EMAIL);
        home.setCity("Bengaluru");
        home.setPin("560001");
        home.setPhoneCountryCode("+91");
        home.setPhoneNumber("9876543210");
        home.setState("Karnataka");
        home.setCountry("India");
        home.setDefaultAddress(true);
        addresses.save(home);

        coupons.save(new Coupon("WELCOME100", CouponType.FLAT, new BigDecimal("100.00"), new BigDecimal("300.00")));
        coupons.save(new Coupon("READ10", CouponType.PERCENT, new BigDecimal("10.00"), BigDecimal.ZERO));

        review(b7, "John Smith", 5, "A refreshing path to clarity. Short, kind and genuinely useful.");
        review(b1, "Meera K", 4, "Clear ideas I could use the same day.");
        review(b2, "Sam D", 5, "Changed how I plan my study time.");
        review(b3, "Priya N", 4, "Practical and motivating.");
        review(b4, "Rohan V", 5, "Could not put it down after midnight.");
        review(b5, "Anita S", 5, "Beautiful and moving.");
        review(b6, "Dev P", 4, "Big ideas, great pacing.");
        review(b8, "Lena M", 4, "Creepy in the best way.");
        review(b9, "Kiran T", 5, "My daughter asks for it every night.");

        pastOrder(demo, home, List.of(b3, b7));

        log.info("event=seed_complete books={} members={}", books.count(), members.count());
    }


    /** Delivered order from 10 days ago so My Orders, Buy It Again and recommendations have data. */
    private void pastOrder(Member member, Address address, List<Book> bought) {
        BigDecimal subtotal = bought.stream().map(Book::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        Pricing p = pricing.price(subtotal, null, 0, member.getGiftPoints());
        Instant placed = clock.instant().minus(Duration.ofDays(10));
        Order order = new Order();
        order.setMember(member);
        order.setStatus(OrderStatus.DELIVERED);
        order.setPrice(p.price());
        order.setTax(p.tax());
        order.setDeliveryCharges(p.deliveryCharges());
        order.setDiscount(p.discount());
        order.setGiftPointsRedeemed(0);
        order.setGiftPointsValue(p.giftPointsValue());
        order.setTotal(p.total());
        order.setFirstName(address.getFirstName());
        order.setLastName(address.getLastName());
        order.setAddressLine1(address.getAddressLine1());
        order.setAddressLine2(address.getAddressLine2());
        order.setEmail(address.getEmail());
        order.setCity(address.getCity());
        order.setPin(address.getPin());
        order.setPhoneCountryCode(address.getPhoneCountryCode());
        order.setPhoneNumber(address.getPhoneNumber());
        order.setState(address.getState());
        order.setCountry(address.getCountry());
        order.setCreatedAt(placed);
        order.setCancelDeadline(placed.plus(Duration.ofHours(48)));
        order.setDeliveryBy(LocalDate.now(clock).minusDays(5));
        for (Book b : bought) {
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setBook(b);
            item.setQuantity(1);
            item.setUnitPrice(b.getPrice());
            order.getItems().add(item);
        }
        orders.save(order);

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setMethod(PaymentMethod.CREDIT_CARD);
        payment.setAmount(order.getTotal());
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setGatewayReference("MOCK-SEED0001");
        payment.setMaskedInstrument("XXXX-XXXX-XXXX-4242");
        payment.setCreatedAt(placed);
        payments.save(payment);

        Shipment shipment = new Shipment();
        shipment.setOrder(order);
        shipment.setStatus(ShipmentStatus.DELIVERED);
        shipment.setRate(order.getDeliveryCharges());
        shipment.setEstimatedDelivery(order.getDeliveryBy());
        shipments.save(shipment);
    }

    private String demoPassword() {
        if (configuredDemoPassword != null && !configuredDemoPassword.isBlank()) {
            return configuredDemoPassword;
        }
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        String generated = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        // The only place a credential is logged: a random, in-memory demo password so the developer can log in.
        // Set BOOKWORM_DEMO_PASSWORD to choose your own and nothing is logged.
        log.info("event=demo_credentials email={} generatedPassword={}", DEMO_EMAIL, generated);
        return generated;
    }

    private Author author(String name, String bio, String photoUrl) {
        return authors.save(new Author(name, bio, photoUrl));
    }

    private Book book(String title, String shortDescription, String description, BookFormat format, String price,
            String cover, Author author, Publisher publisher, int copiesSold, boolean bestseller, LocalDate publishedOn,
            Map<String, Category> cat, Map<String, Tag> tag, List<String> categoryNames, List<String> tagNames) {
        Book book = new Book();
        book.setTitle(title);
        book.setShortDescription(shortDescription);
        book.setDescription(description);
        book.setFormat(format);
        book.setLanguage("English");
        book.setPrice(new BigDecimal(price));
        book.setCoverUrl("/covers/" + cover + ".jpg");
        book.setAuthor(author);
        book.setPublisher(publisher);
        book.setCopiesSold(copiesSold);
        book.setBestseller(bestseller);
        book.setPublishedOn(publishedOn);
        book.setCreatedAt(clock.instant());
        categoryNames.forEach(n -> book.getCategories().add(cat.get(n)));
        tagNames.forEach(n -> book.getTags().add(tag.get(n)));
        return books.save(book);
    }

    /** Reviewers are registered members without a password or email, so they cannot log in. */
    private void review(Book book, String reviewerName, int stars, String text) {
        String[] parts = reviewerName.split(" ", 2);
        Member reviewer = new Member();
        reviewer.setFirstName(parts[0]);
        reviewer.setLastName(parts.length > 1 ? parts[1] : "");
        reviewer.setType(MemberType.REGISTERED);
        reviewer.setRole(Role.CUSTOMER);
        reviewer.setEntitlements("PUBLIC");
        members.save(reviewer);
        Review r = new Review();
        r.setBook(book);
        r.setMember(reviewer);
        r.setText(text.length() > 100 ? text.substring(0, 100) : text);
        r.setStars(stars);
        r.setCreatedAt(clock.instant());
        reviews.save(r);
    }

    static String slug(String name) {
        return name.toLowerCase(Locale.ROOT).replace("&", "and").replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }
}
