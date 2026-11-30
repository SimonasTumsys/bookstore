package com.bookworm.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record CategoryDto(Long id, String name, String slug) {
    }

    public record PublisherDto(Long id, String name) {
    }

    public record TagDto(Long id, String name) {
    }

    public record AuthorSummaryDto(Long id, String name) {
    }

    public record AuthorDto(Long id, String name, String bio, String photoUrl, boolean following,
            List<BookSummaryDto> books) {
    }

    /** Book card shown on landing, catalogue, related reads and cart. */
    public record BookSummaryDto(Long id, String title, AuthorSummaryDto author, String shortDescription,
            String format, List<TagDto> tags, BigDecimal price, String currency, LocalDate deliveryBy,
            String coverUrl, double rating) {
    }

    public record BookDetailDto(Long id, String title, AuthorDto author, String shortDescription, String format,
            List<TagDto> tags, BigDecimal price, String currency, LocalDate deliveryBy, String coverUrl,
            double rating, String backCoverUrl, String description, PublisherDto publisher, String language,
            int copiesSold, int reviewCount, List<CategoryDto> categories, boolean inWishlist) {
    }

    public record BookPageDto(List<BookSummaryDto> content, int page, int size, long totalElements, int totalPages) {
    }

    public record HomeSectionsDto(List<BookSummaryDto> recommendedForYou, List<BookSummaryDto> bestsellersThisMonth,
            List<BookSummaryDto> newLaunches) {
    }

    public record ReviewDto(Long id, String reviewerName, String text, int stars, Instant createdAt) {
    }

    public record ReviewInput(
            @NotBlank @Size(min = 1, max = 100) String text,
            @Min(1) @Max(5) int stars) {
    }
}
