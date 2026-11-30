package com.bookworm.catalog;

import com.bookworm.catalog.CatalogMapper.Rating;
import com.bookworm.domain.Author;
import com.bookworm.domain.Book;
import com.bookworm.domain.BookFormat;
import com.bookworm.domain.Member;
import com.bookworm.domain.OrderStatus;
import com.bookworm.domain.Review;
import com.bookworm.dto.CatalogDtos.AuthorDto;
import com.bookworm.dto.CatalogDtos.BookDetailDto;
import com.bookworm.dto.CatalogDtos.BookPageDto;
import com.bookworm.dto.CatalogDtos.BookSummaryDto;
import com.bookworm.dto.CatalogDtos.CategoryDto;
import com.bookworm.dto.CatalogDtos.HomeSectionsDto;
import com.bookworm.dto.CatalogDtos.PublisherDto;
import com.bookworm.dto.CatalogDtos.ReviewDto;
import com.bookworm.dto.CatalogDtos.ReviewInput;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.AuthorRepository;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.CategoryRepository;
import com.bookworm.repository.MemberRepository;
import com.bookworm.repository.OrderRepository;
import com.bookworm.repository.PublisherRepository;
import com.bookworm.repository.ReviewRepository;
import com.bookworm.shipping.DeliveryService;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogService {

    private static final int SECTION_SIZE = 3;
    private static final Set<OrderStatus> PURCHASED = Set.of(OrderStatus.CONFIRMED, OrderStatus.SHIPPED,
            OrderStatus.DELIVERED, OrderStatus.RETURN_REQUESTED);

    private final BookRepository books;
    private final CategoryRepository categories;
    private final PublisherRepository publishers;
    private final AuthorRepository authors;
    private final ReviewRepository reviews;
    private final OrderRepository orders;
    private final MemberRepository members;
    private final CatalogMapper mapper;
    private final DeliveryService delivery;
    private final Clock clock;

    public CatalogService(BookRepository books, CategoryRepository categories, PublisherRepository publishers,
            AuthorRepository authors, ReviewRepository reviews, OrderRepository orders, MemberRepository members,
            CatalogMapper mapper, DeliveryService delivery, Clock clock) {
        this.books = books;
        this.categories = categories;
        this.publishers = publishers;
        this.authors = authors;
        this.reviews = reviews;
        this.orders = orders;
        this.members = members;
        this.mapper = mapper;
        this.delivery = delivery;
        this.clock = clock;
    }

    public List<CategoryDto> listCategories() {
        return categories.findAllByOrderByIdAsc().stream().map(mapper::category).toList();
    }

    public List<PublisherDto> listPublishers() {
        return publishers.findAll().stream().map(mapper::publisher).toList();
    }

    public BookPageDto search(String q, String category, Long publisherId, String language, BookFormat format,
            BigDecimal minPrice, BigDecimal maxPrice, String sort, int page, int size) {
        Specification<Book> spec = Specification.allOf(BookSpecifications.text(q),
                BookSpecifications.category(category), BookSpecifications.publisher(publisherId),
                BookSpecifications.language(language), BookSpecifications.format(format),
                BookSpecifications.minPrice(minPrice), BookSpecifications.maxPrice(maxPrice));
        String mode = sort == null ? "relevance" : sort;

        if ("rating".equals(mode)) {
            // Average rating is derived from reviews, so rank in memory (demo-scale catalogue) and slice.
            List<Book> all = new ArrayList<>(books.findAll(spec));
            var ratings = mapper.ratings(all.stream().map(Book::getId).toList());
            all.sort(Comparator.comparingDouble((Book b) -> -ratings.getOrDefault(b.getId(), new Rating(0, 0))
                    .average()).thenComparing(Book::getId));
            int from = Math.min(page * size, all.size());
            int to = Math.min(from + size, all.size());
            List<BookSummaryDto> content = mapper.summaries(all.subList(from, to));
            return new BookPageDto(content, page, size, all.size(), (int) Math.ceil(all.size() / (double) size));
        }

        Sort order = switch (mode) {
            case "price_asc" -> Sort.by("price").ascending().and(Sort.by("id"));
            case "price_desc" -> Sort.by("price").descending().and(Sort.by("id"));
            case "newest" -> Sort.by("publishedOn").descending().and(Sort.by("id").descending());
            default -> Sort.by("copiesSold").descending().and(Sort.by("id"));
        };
        var result = books.findAll(spec, PageRequest.of(page, size, order));
        return new BookPageDto(mapper.summaries(result.getContent()), page, size, result.getTotalElements(),
                result.getTotalPages());
    }

    public HomeSectionsDto home(Member member) {
        List<Book> recommended = recommendedFor(member);
        return new HomeSectionsDto(mapper.summaries(recommended),
                mapper.summaries(books.findTop3ByBestsellerTrueOrderByCopiesSoldDesc()),
                mapper.summaries(books.findTop3ByOrderByPublishedOnDescIdDesc()));
    }

    /** Authors and categories from past purchases, excluding what was already bought; top rated otherwise. */
    private List<Book> recommendedFor(Member member) {
        Set<Long> boughtIds = new HashSet<>();
        Set<Long> authorIds = new HashSet<>();
        Set<Long> categoryIds = new HashSet<>();
        if (member != null && member.isRegistered()) {
            orders.findByMemberIdOrderByCreatedAtDesc(member.getId()).stream()
                    .filter(o -> PURCHASED.contains(o.getStatus()))
                    .flatMap(o -> o.getItems().stream())
                    .forEach(i -> {
                        Book b = i.getBook();
                        boughtIds.add(b.getId());
                        authorIds.add(b.getAuthor().getId());
                        b.getCategories().forEach(c -> categoryIds.add(c.getId()));
                    });
        }
        List<Book> all = books.findAll();
        var ratings = mapper.ratings(all.stream().map(Book::getId).toList());
        Comparator<Book> byRating = Comparator
                .comparingDouble((Book b) -> -ratings.getOrDefault(b.getId(), new Rating(0, 0)).average())
                .thenComparing(Book::getId);

        List<Book> picks = new ArrayList<>();
        if (!boughtIds.isEmpty()) {
            all.stream().filter(b -> !boughtIds.contains(b.getId()))
                    .filter(b -> authorIds.contains(b.getAuthor().getId())
                            || b.getCategories().stream().anyMatch(c -> categoryIds.contains(c.getId())))
                    .sorted(byRating).limit(SECTION_SIZE).forEach(picks::add);
        }
        if (picks.size() < SECTION_SIZE) {
            Set<Long> taken = new HashSet<>(boughtIds);
            picks.forEach(b -> taken.add(b.getId()));
            all.stream().filter(b -> !taken.contains(b.getId())).sorted(byRating)
                    .limit(SECTION_SIZE - picks.size()).forEach(picks::add);
        }
        return picks;
    }

    public BookDetailDto detail(Long bookId, Member member) {
        Book b = find(bookId);
        Rating rating = mapper.ratings(List.of(bookId)).getOrDefault(bookId, new Rating(0, 0));
        boolean inWishlist = false;
        boolean following = false;
        if (member != null) {
            Member fresh = members.findById(member.getId()).orElse(null);
            if (fresh != null) {
                inWishlist = fresh.getWishlist().stream().anyMatch(w -> w.getId().equals(bookId));
                following = fresh.getFollowedAuthors().stream().anyMatch(a -> a.getId().equals(b.getAuthor().getId()));
            }
        }
        AuthorDto author = authorDto(b.getAuthor(), following, List.of());
        String cover = b.getDetailCoverUrl() != null ? b.getDetailCoverUrl() : b.getCoverUrl();
        return new BookDetailDto(b.getId(), b.getTitle(), author, b.getShortDescription(), b.getFormat().name(),
                mapper.tags(b), b.getPrice(), CatalogMapper.CURRENCY, delivery.deliveryDate(b.getFormat()), cover,
                rating.average(), b.getBackCoverUrl(), b.getDescription(), mapper.publisher(b.getPublisher()),
                b.getLanguage(), b.getCopiesSold(), rating.count(),
                b.getCategories().stream().map(mapper::category).toList(), inWishlist);
    }

    public List<BookSummaryDto> related(Long bookId) {
        Book base = find(bookId);
        Set<Long> categoryIds = new HashSet<>();
        base.getCategories().forEach(c -> categoryIds.add(c.getId()));
        Set<Long> tagIds = new HashSet<>();
        base.getTags().forEach(t -> tagIds.add(t.getId()));
        List<Book> sameAuthor = new ArrayList<>();
        List<Book> overlapping = new ArrayList<>();
        for (Book b : books.findAll()) {
            if (b.getId().equals(bookId)) {
                continue;
            }
            if (b.getAuthor().getId().equals(base.getAuthor().getId())) {
                sameAuthor.add(b);
            } else if (b.getCategories().stream().anyMatch(c -> categoryIds.contains(c.getId()))
                    || b.getTags().stream().anyMatch(t -> tagIds.contains(t.getId()))) {
                overlapping.add(b);
            }
        }
        overlapping.sort(Comparator.comparingInt((Book b) -> -sharedTags(b, tagIds)).thenComparing(Book::getId));
        List<Book> result = new ArrayList<>(new LinkedHashSet<>(sameAuthor));
        result.addAll(overlapping);
        return mapper.summaries(result.stream().limit(SECTION_SIZE).toList());
    }

    private static int sharedTags(Book b, Set<Long> tagIds) {
        return (int) b.getTags().stream().filter(t -> tagIds.contains(t.getId())).count();
    }

    public List<ReviewDto> listReviews(Long bookId) {
        find(bookId);
        return reviews.findByBookIdOrderByCreatedAtDescIdDesc(bookId).stream().map(mapper::review).toList();
    }

    @Transactional
    public ReviewDto addReview(Long bookId, Member member, ReviewInput input) {
        Book book = find(bookId);
        Review r = new Review();
        r.setBook(book);
        r.setMember(members.getReferenceById(member.getId()));
        r.setText(input.text().trim());
        r.setStars(input.stars());
        r.setCreatedAt(clock.instant());
        if (r.getText().isEmpty()) {
            throw ApiException.badRequest("Review text is required");
        }
        reviews.save(r);
        return new ReviewDto(r.getId(), (member.getFirstName() + " " + member.getLastName()).trim(), r.getText(),
                r.getStars(), r.getCreatedAt());
    }

    public AuthorDto author(Long authorId, Member member) {
        Author a = authors.findById(authorId).orElseThrow(() -> ApiException.notFound("Author not found"));
        boolean following = member != null && members.findById(member.getId())
                .map(m -> m.getFollowedAuthors().stream().anyMatch(f -> f.getId().equals(authorId))).orElse(false);
        return authorDto(a, following, mapper.summaries(books.findByAuthorId(authorId)));
    }

    private AuthorDto authorDto(Author a, boolean following, List<BookSummaryDto> authorBooks) {
        return new AuthorDto(a.getId(), a.getName(), a.getBio(), a.getPhotoUrl(), following, authorBooks);
    }

    private Book find(Long id) {
        return books.findById(id).orElseThrow(() -> ApiException.notFound("Book not found"));
    }
}
