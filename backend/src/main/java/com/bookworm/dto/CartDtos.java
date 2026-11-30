package com.bookworm.dto;

import com.bookworm.dto.CatalogDtos.BookSummaryDto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.util.List;

public final class CartDtos {

    private CartDtos() {
    }

    public record CartItemDto(BookSummaryDto book, int quantity, BigDecimal lineTotal) {
    }

    /** Grand Total panel. total = price + tax + deliveryCharges - discount - giftPointsValue. */
    public record TotalsDto(int itemCount, BigDecimal price, BigDecimal tax, BigDecimal deliveryCharges,
            BigDecimal discount, int giftPointsRedeemed, BigDecimal giftPointsValue, BigDecimal total,
            String couponCode) {
    }

    public record CartDto(List<CartItemDto> items, TotalsDto totals) {
    }

    public record CartItemInput(
            @NotNull Long bookId,
            @Min(1) @Max(10) Integer quantity) {
    }

    public record CartQuantityInput(@Min(1) @Max(10) int quantity) {
    }

    public record CouponInput(@NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{3,30}$") String code) {
    }

    public record GiftPointsInput(@Min(0) int points) {
    }
}
