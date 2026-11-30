package com.bookworm.dto;

import com.bookworm.dto.AddressDtos.AddressInput;
import com.bookworm.dto.CartDtos.TotalsDto;
import com.bookworm.dto.CatalogDtos.BookSummaryDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    /** Provide either savedAddressId or a full address. */
    public record CheckoutRequest(Long savedAddressId, @Valid AddressInput address, Boolean saveAddress) {
    }

    public record ReturnRequest(@NotBlank @Size(max = 200) String reason) {
    }

    public record OrderItemDto(BookSummaryDto book, int quantity, BigDecimal unitPrice) {
    }

    public record OrderDto(Long id, String status, List<OrderItemDto> items, TotalsDto totals,
            AddressInput deliveryAddress, Instant createdAt, Instant cancelDeadline, boolean cancellable,
            LocalDate deliveryBy) {
    }

    /**
     * Payment details as typed on the payment screen. Card data is validated for format only, never stored, and
     * toString is overridden so it can never reach a log line.
     */
    public record PaymentRequest(
            com.bookworm.domain.PaymentMethod method,
            @Pattern(regexp = "^[0-9]{4}-?[0-9]{4}-?[0-9]{4}-?[0-9]{4}$") String cardNumber,
            @Size(max = 80) String nameOnCard,
            @Pattern(regexp = "^[0-9]{3,4}$") String cvv,
            @Pattern(regexp = "^(0[1-9]|1[0-2])/[0-9]{4}$") String expiry,
            @Pattern(regexp = "^[A-Za-z0-9._-]{2,50}@[A-Za-z0-9]{2,30}$") String upiId,
            @Size(max = 50) String walletId) {

        @Override
        public String toString() {
            return "PaymentRequest[method=" + method + "]";
        }
    }

    public record PaymentDto(Long id, Long orderId, String method, BigDecimal amount, String status,
            String gatewayReference, String maskedInstrument, Instant createdAt) {
    }

    public record ShipmentDto(Long orderId, String status, BigDecimal rate, LocalDate estimatedDelivery,
            boolean returnShipmentRequested) {
    }

    public record ShippingEstimateDto(BigDecimal rate, LocalDate estimatedDelivery) {
    }
}
