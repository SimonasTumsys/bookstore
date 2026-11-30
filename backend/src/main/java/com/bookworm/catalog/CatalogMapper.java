package com.bookworm.catalog;

import com.bookworm.domain.Author;
import com.bookworm.domain.Book;
import com.bookworm.domain.Category;
import com.bookworm.domain.Publisher;
import com.bookworm.domain.Review;
import com.bookworm.domain.Tag;
import com.bookworm.dto.CatalogDtos.AuthorSummaryDto;
import com.bookworm.dto.CatalogDtos.BookSummaryDto;
import com.bookworm.dto.CatalogDtos.CategoryDto;
import com.bookworm.dto.CatalogDtos.PublisherDto;
import com.bookworm.dto.CatalogDtos.ReviewDto;
import com.bookworm.dto.CatalogDtos.TagDto;
import com.bookworm.repository.ReviewRepository;
import com.bookworm.shipping.DeliveryService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Maps catalogue entities to DTOs. Call inside a transaction: associations are lazy. */
@Component
public class CatalogMapper {

    public static final String CURRENCY = "INR";

    private final ReviewRepository reviews;
    private final DeliveryService delivery;

    public CatalogMapper(ReviewRepository reviews, DeliveryService delivery) {
        this.reviews = reviews;
        this.delivery = delivery;
    }

    public record Rating(double average, int count) {
        static final Rating NONE = new Rating(0, 0);
    }

    /** One query for the ratings of all given books. */
    public Map<Long, Rating> ratings(Collection<Long> bookIds) {
        Map<Long, Rating> result = new HashMap<>();
        if (bookIds.isEmpty()) {
            return result;
        }
        for (Object[] row : reviews.ratingsFor(bookIds)) {
            double avg = BigDecimal.valueOf(((Number) row[1]).doubleValue()).setScale(1, RoundingMode.HALF_UP)
                    .doubleValue();
            result.put((Long) row[0], new Rating(avg, ((Number) row[2]).intValue()));
        }
        return result;
    }

    public List<BookSummaryDto> summaries(List<Book> books) {
        Map<Long, Rating> ratings = ratings(books.stream().map(Book::getId).toList());
        return books.stream().map(b -> summary(b, ratings.getOrDefault(b.getId(), Rating.NONE))).toList();
    }

    public BookSummaryDto summary(Book b, Rating rating) {
        return new BookSummaryDto(b.getId(), b.getTitle(), authorSummary(b.getAuthor()), b.getShortDescription(),
                b.getFormat().name(), tags(b), b.getPrice(), CURRENCY, delivery.deliveryDate(b.getFormat()),
                b.getCoverUrl(), rating.average());
    }

    public AuthorSummaryDto authorSummary(Author a) {
        return new AuthorSummaryDto(a.getId(), a.getName());
    }

    public List<TagDto> tags(Book b) {
        return b.getTags().stream().sorted(Comparator.comparing(Tag::getId)).map(t -> new TagDto(t.getId(),
                t.getName())).toList();
    }

    public CategoryDto category(Category c) {
        return new CategoryDto(c.getId(), c.getName(), c.getSlug());
    }

    public PublisherDto publisher(Publisher p) {
        return new PublisherDto(p.getId(), p.getName());
    }

    public ReviewDto review(Review r) {
        String name = (r.getMember().getFirstName() + " " + r.getMember().getLastName()).trim();
        return new ReviewDto(r.getId(), name, r.getText(), r.getStars(), r.getCreatedAt());
    }
}
