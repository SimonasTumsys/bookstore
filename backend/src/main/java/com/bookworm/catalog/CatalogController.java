package com.bookworm.catalog;

import com.bookworm.domain.BookFormat;
import com.bookworm.domain.Member;
import com.bookworm.dto.CatalogDtos.AuthorDto;
import com.bookworm.dto.CatalogDtos.BookDetailDto;
import com.bookworm.dto.CatalogDtos.BookPageDto;
import com.bookworm.dto.CatalogDtos.BookSummaryDto;
import com.bookworm.dto.CatalogDtos.CategoryDto;
import com.bookworm.dto.CatalogDtos.HomeSectionsDto;
import com.bookworm.dto.CatalogDtos.PublisherDto;
import com.bookworm.dto.CatalogDtos.ReviewDto;
import com.bookworm.dto.CatalogDtos.ReviewInput;
import com.bookworm.security.CurrentMember;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@Tag(name = "Catalog")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return catalog.listCategories();
    }

    @GetMapping("/publishers")
    public List<PublisherDto> publishers() {
        return catalog.listPublishers();
    }

    @GetMapping("/books")
    public BookPageDto search(
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(required = false) @Size(max = 60) String category,
            @RequestParam(required = false) Long publisherId,
            @RequestParam(required = false) @Size(max = 30) String language,
            @RequestParam(required = false) BookFormat format,
            @RequestParam(required = false) @PositiveOrZero BigDecimal minPrice,
            @RequestParam(required = false) @PositiveOrZero BigDecimal maxPrice,
            @RequestParam(defaultValue = "relevance")
            @Pattern(regexp = "relevance|price_asc|price_desc|newest|rating") String sort,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size) {
        return catalog.search(q, category, publisherId, language, format, minPrice, maxPrice, sort, page, size);
    }

    /** Guests and anonymous callers get the default (top rated) recommendations rather than an error. */
    @GetMapping("/books/home")
    public HomeSectionsDto home(@CurrentMember(allowGuest = true, optional = true) Member member) {
        return catalog.home(member);
    }

    @GetMapping("/books/{bookId}")
    public BookDetailDto book(@PathVariable Long bookId,
            @CurrentMember(allowGuest = true, optional = true) Member member) {
        return catalog.detail(bookId, member);
    }

    @GetMapping("/books/{bookId}/related")
    public List<BookSummaryDto> related(@PathVariable Long bookId) {
        return catalog.related(bookId);
    }

    @GetMapping("/books/{bookId}/reviews")
    public List<ReviewDto> reviews(@PathVariable Long bookId) {
        return catalog.listReviews(bookId);
    }

    @PostMapping("/books/{bookId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto addReview(@PathVariable Long bookId, @CurrentMember Member member,
            @Valid @RequestBody ReviewInput input) {
        return catalog.addReview(bookId, member, input);
    }

    @GetMapping("/authors/{authorId}")
    public AuthorDto author(@PathVariable Long authorId,
            @CurrentMember(allowGuest = true, optional = true) Member member) {
        return catalog.author(authorId, member);
    }
}
