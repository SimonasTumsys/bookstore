package com.bookworm.payment;

import com.bookworm.cart.CartService;
import com.bookworm.domain.Member;
import com.bookworm.domain.Order;
import com.bookworm.domain.OrderItem;
import com.bookworm.domain.OrderStatus;
import com.bookworm.domain.Payment;
import com.bookworm.domain.PaymentMethod;
import com.bookworm.domain.PaymentStatus;
import com.bookworm.domain.Shipment;
import com.bookworm.domain.ShipmentStatus;
import com.bookworm.dto.OrderDtos.PaymentDto;
import com.bookworm.dto.OrderDtos.PaymentRequest;
import com.bookworm.exception.ApiException;
import com.bookworm.payment.PaymentGateway.GatewayResult;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.MemberRepository;
import com.bookworm.repository.OrderRepository;
import com.bookworm.repository.PaymentRepository;
import com.bookworm.repository.ShipmentRepository;
import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final ShipmentRepository shipments;
    private final MemberRepository members;
    private final BookRepository books;
    private final CartService cart;
    private final PaymentGateway gateway;
    private final Clock clock;

    public PaymentService(OrderRepository orders, PaymentRepository payments, ShipmentRepository shipments,
            MemberRepository members, BookRepository books, CartService cart, PaymentGateway gateway,
            Clock clock) {
        this.orders = orders;
        this.payments = payments;
        this.shipments = shipments;
        this.members = members;
        this.books = books;
        this.cart = cart;
        this.gateway = gateway;
        this.clock = clock;
    }

    /**
     * Charges the order total (always the server-side value). A declined payment is recorded as FAILED and the
     * order stays PENDING_PAYMENT. Success confirms the order, spends gift points, clears the cart and creates the
     * shipment.
     */
    public PaymentDto pay(Member member, Long orderId, PaymentRequest request) {
        // Lock the order first, then re-check its status: a second simultaneous payment waits here and is rejected.
        Order order = orders.findByIdAndMemberIdForUpdate(orderId, member.getId())
                .orElseThrow(() -> ApiException.notFound("Order not found"));
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw ApiException.conflict("Order is not awaiting payment");
        }
        String instrument = instrumentFor(request);

        Member owner = members.findByIdForUpdate(member.getId())
                .orElseThrow(() -> ApiException.unauthorized("Authentication required"));
        if (order.getGiftPointsRedeemed() > owner.getGiftPoints()) {
            throw ApiException.conflict("Gift points balance is no longer sufficient");
        }

        GatewayResult result = gateway.charge(request.method(), order.getTotal(), instrument);
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setMethod(request.method());
        payment.setAmount(order.getTotal());
        payment.setGatewayReference(result.reference());
        payment.setMaskedInstrument(result.maskedInstrument());
        payment.setCreatedAt(clock.instant());

        if (!result.approved()) {
            payment.setStatus(PaymentStatus.FAILED);
            payments.save(payment);
            log.warn("event=payment_declined orderId={}", order.getId());
            return toDto(payment);
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        payments.save(payment);
        order.setStatus(OrderStatus.CONFIRMED);
        owner.setGiftPoints(owner.getGiftPoints() - order.getGiftPointsRedeemed());
        for (OrderItem item : order.getItems()) {
            books.addCopiesSold(item.getBook().getId(), item.getQuantity());
        }
        cart.reset(owner);

        Shipment shipment = new Shipment();
        shipment.setOrder(order);
        shipment.setStatus(ShipmentStatus.PENDING);
        shipment.setRate(order.getDeliveryCharges());
        shipment.setEstimatedDelivery(order.getDeliveryBy());
        shipments.save(shipment);
        log.info("event=payment_success orderId={} paymentId={}", order.getId(), payment.getId());
        return toDto(payment);
    }

    @Transactional(readOnly = true)
    public PaymentDto get(Member member, Long orderId, Long paymentId) {
        orders.findByIdAndMemberId(orderId, member.getId()).orElseThrow(() -> ApiException.notFound("Order not found"));
        return payments.findByIdAndOrderId(paymentId, orderId).map(this::toDto)
                .orElseThrow(() -> ApiException.notFound("Payment not found"));
    }

    /**
     * Refunds successful payments of the order, gives the redeemed gift points back and takes the sold copies off
     * the book counters. The caller must hold the order row lock.
     */
    public void refundOrder(Order order) {
        List<Payment> paid = payments.findByOrderIdOrderByIdAsc(order.getId()).stream()
                .filter(p -> p.getStatus() == PaymentStatus.SUCCESS).toList();
        for (Payment p : paid) {
            gateway.refund(p.getGatewayReference(), p.getAmount());
            p.setStatus(PaymentStatus.REFUNDED);
        }
        if (!paid.isEmpty()) {
            for (OrderItem item : order.getItems()) {
                books.removeCopiesSold(item.getBook().getId(), item.getQuantity());
            }
        }
        if (!paid.isEmpty() && order.getGiftPointsRedeemed() > 0) {
            Member owner = members.findByIdForUpdate(order.getMember().getId()).orElseThrow();
            owner.setGiftPoints(owner.getGiftPoints() + order.getGiftPointsRedeemed());
        }
    }

    private String instrumentFor(PaymentRequest r) {
        if (r.method() == null) {
            throw ApiException.badRequest("Payment method is required");
        }
        return switch (r.method()) {
            case CREDIT_CARD, DEBIT_CARD -> {
                require(r.cardNumber(), "Card number is required");
                require(r.nameOnCard(), "Name on card is required");
                require(r.cvv(), "CVV is required");
                require(r.expiry(), "Expiry date is required");
                String[] parts = r.expiry().split("/");
                YearMonth expiry = YearMonth.of(Integer.parseInt(parts[1]), Integer.parseInt(parts[0]));
                if (expiry.isBefore(YearMonth.now(clock))) {
                    throw ApiException.badRequest("Card has expired");
                }
                yield r.cardNumber();
            }
            case UPI -> {
                require(r.upiId(), "UPI id is required");
                yield r.upiId();
            }
            case WALLET -> {
                require(r.walletId(), "Wallet id is required");
                yield r.walletId();
            }
        };
    }

    private static void require(String value, String message) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest(message);
        }
    }

    PaymentDto toDto(Payment p) {
        return new PaymentDto(p.getId(), p.getOrder().getId(), p.getMethod().name(), p.getAmount(),
                p.getStatus().name(), p.getGatewayReference(), p.getMaskedInstrument(), p.getCreatedAt());
    }
}
