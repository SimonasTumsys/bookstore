package com.bookworm.catalog;

import com.bookworm.domain.Book;
import com.bookworm.domain.BookFormat;
import jakarta.persistence.criteria.JoinType;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** Type-safe criteria queries only. User input is always a bound parameter, never concatenated. */
final class BookSpecifications {

    private static final char ESC = '\\';

    /** Matches everything. Spring Data JPA 4 rejects null specifications in allOf. */
    private static final Specification<Book> NONE = (root, query, cb) -> cb.conjunction();

    private BookSpecifications() {
    }

    static Specification<Book> text(String q) {
        if (q == null || q.isBlank()) {
            return NONE;
        }
        String pattern = "%" + escape(q.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, ESC),
                cb.like(cb.lower(root.get("shortDescription")), pattern, ESC),
                cb.like(cb.lower(root.join("author").get("name")), pattern, ESC));
    }

    static Specification<Book> category(String slug) {
        if (slug == null || slug.isBlank()) {
            return NONE;
        }
        return (root, query, cb) -> {
            query.distinct(true);
            return cb.equal(root.join("categories", JoinType.INNER).get("slug"), slug);
        };
    }

    static Specification<Book> publisher(Long publisherId) {
        return publisherId == null ? NONE : (root, query, cb) -> cb.equal(root.get("publisher").get("id"),
                publisherId);
    }

    static Specification<Book> language(String language) {
        if (language == null || language.isBlank()) {
            return NONE;
        }
        return (root, query, cb) -> cb.equal(cb.lower(root.get("language")), language.trim().toLowerCase(Locale.ROOT));
    }

    static Specification<Book> format(BookFormat format) {
        return format == null ? NONE : (root, query, cb) -> cb.equal(root.get("format"), format);
    }

    static Specification<Book> minPrice(BigDecimal min) {
        return min == null ? NONE : (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), min);
    }

    static Specification<Book> maxPrice(BigDecimal max) {
        return max == null ? NONE : (root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), max);
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
