package com.bookworm.order;

import com.bookworm.cart.CartService;
import com.bookworm.cart.PricingService.Pricing;
import com.bookworm.catalog.CatalogMapper;
import com.bookworm.domain.Address;
import com.bookworm.domain.CartItem;
import com.bookworm.domain.Member;
import com.bookworm.domain.Order;
import com.bookworm.domain.OrderItem;
import com.bookworm.domain.OrderStatus;
import com.bookworm.domain.Shipment;
import com.bookworm.domain.ShipmentStatus;
import com.bookworm.dto.AddressDtos.AddressInput;
import com.bookworm.dto.CartDtos.CartDto;
import com.bookworm.dto.CartDtos.TotalsDto;
import com.bookworm.dto.OrderDtos.CheckoutRequest;
import com.bookworm.dto.OrderDtos.OrderDto;
import com.bookworm.dto.OrderDtos.OrderItemDto;
import com.bookworm.dto.OrderDtos.ReturnRequest;
import com.bookworm.exception.ApiException;
import com.bookworm.payment.PaymentService;
import com.bookworm.repository.AddressRepository;
import com.bookworm.repository.MemberRepository;
import com.bookworm.repository.OrderRepository;
import com.bookworm.repository.ShipmentRepository;
import com.bookworm.shipping.DeliveryService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderService {

    public static final Duration CANCEL_WINDOW = Duration.ofHours(48);
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orders;
    private final AddressRepository addresses;
    private final ShipmentRepository shipments;
    private final MemberRepository members;
    private final CartService cart;
    private final PaymentService payments;
    private final CatalogMapper catalogMapper;
    private final DeliveryService delivery;
    private final Clock clock;

    public OrderService(OrderRepository orders, AddressRepository addresses, ShipmentRepository shipments,
            MemberRepository members, CartService cart, PaymentService payments, CatalogMapper catalogMapper,
            DeliveryService delivery, Clock clock) {
        this.orders = orders;
        this.addresses = addresses;
        this.shipments = shipments;
        this.members = members;
        this.cart = cart;
        this.payments = payments;
        this.catalogMapper = catalogMapper;
        this.delivery = delivery;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<OrderDto> list(Member member) {
        return orders.findByMemberIdOrderByCreatedAtDesc(member.getId()).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public OrderDto get(Member member, Long orderId) {
        return toDto(owned(member, orderId));
    }

    /** Creates a PENDING_PAYMENT order from the cart. Totals are recomputed here, never taken from the client. */
    public OrderDto checkout(Member member, CheckoutRequest request) {
        List<CartItem> items = cart.currentItems(member);
        if (items.isEmpty()) {
            throw ApiException.badRequest("Cart is empty");
        }
        AddressInput address = resolveAddress(member, request);
        Pricing pricing = cart.currentPricing(member);
        Member owner = members.findById(member.getId()).orElseThrow();

        Instant now = clock.instant();
        Order order = new Order();
        order.setMember(owner);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setPrice(pricing.price());
        order.setTax(pricing.tax());
        order.setDeliveryCharges(pricing.deliveryCharges());
        order.setDiscount(pricing.discount());
        order.setGiftPointsRedeemed(pricing.giftPointsRedeemed());
        order.setGiftPointsValue(pricing.giftPointsValue());
        order.setTotal(pricing.total());
        order.setCouponCode(pricing.discount().signum() > 0 ? owner.getCouponCode() : null);
        copyAddress(order, address);
        order.setCreatedAt(now);
        order.setCancelDeadline(now.plus(CANCEL_WINDOW));
        LocalDate latest = items.stream().map(i -> delivery.deliveryDate(i.getBook().getFormat()))
                .max(Comparator.naturalOrder()).orElseThrow();
        order.setDeliveryBy(latest);
        for (CartItem ci : items) {
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setBook(ci.getBook());
            oi.setQuantity(ci.getQuantity());
            oi.setUnitPrice(ci.getBook().getPrice());
            order.getItems().add(oi);
        }
        orders.save(order);
        log.info("event=order_created orderId={} items={}", order.getId(), items.size());
        return toDto(order);
    }

    /** Modify order: only the delivery address, and only until the order ships. */
    public OrderDto modifyAddress(Member member, Long orderId, AddressInput address) {
        Order order = ownedForUpdate(member, orderId);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT && order.getStatus() != OrderStatus.CONFIRMED) {
            throw ApiException.conflict("Order can no longer be modified");
        }
        copyAddress(order, address);
        return toDto(order);
    }

    /** Cancel within 48 hours of purchase. Refunds the payment and restores gift points. */
    public OrderDto cancel(Member member, Long orderId) {
        Order order = ownedForUpdate(member, orderId);
        if (!isCancellable(order)) {
            throw ApiException.conflict("Order can no longer be cancelled");
        }
        payments.refundOrder(order);
        order.setStatus(OrderStatus.CANCELLED);
        shipments.findByOrderId(orderId).ifPresent(s -> s.setStatus(ShipmentStatus.PENDING));
        log.info("event=order_cancelled orderId={}", order.getId());
        return toDto(order);
    }

    public OrderDto requestReturn(Member member, Long orderId, ReturnRequest request) {
        Order order = ownedForUpdate(member, orderId);
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw ApiException.conflict("Only delivered orders can be returned");
        }
        order.setStatus(OrderStatus.RETURN_REQUESTED);
        Shipment shipment = shipments.findByOrderId(orderId).orElseGet(() -> {
            Shipment s = new Shipment();
            s.setOrder(order);
            s.setRate(order.getDeliveryCharges());
            s.setEstimatedDelivery(order.getDeliveryBy());
            return s;
        });
        shipment.setStatus(ShipmentStatus.RETURN_SHIPMENT);
        shipment.setReturnShipmentRequested(true);
        shipments.save(shipment);
        log.info("event=order_return_requested orderId={}", order.getId());
        return toDto(order);
    }

    /** Buy It Again: add the books of a past order to the cart. */
    public CartDto buyAgain(Member member, Long orderId) {
        Order order = owned(member, orderId);
        CartDto result = null;
        for (OrderItem item : order.getItems()) {
            result = cart.addItem(member, item.getBook().getId(), item.getQuantity());
        }
        return result != null ? result : cart.get(member);
    }

    boolean isCancellable(Order order) {
        return order.getStatus() == OrderStatus.CONFIRMED && clock.instant().isBefore(order.getCancelDeadline());
    }

    private Order owned(Member member, Long orderId) {
        return orders.findByIdAndMemberId(orderId, member.getId())
                .orElseThrow(() -> ApiException.notFound("Order not found"));
    }

    private Order ownedForUpdate(Member member, Long orderId) {
        return orders.findByIdAndMemberIdForUpdate(orderId, member.getId())
                .orElseThrow(() -> ApiException.notFound("Order not found"));
    }

    private AddressInput resolveAddress(Member member, CheckoutRequest request) {
        if (request.savedAddressId() != null) {
            Address saved = addresses.findByIdAndMemberId(request.savedAddressId(), member.getId())
                    .orElseThrow(() -> ApiException.notFound("Address not found"));
            return new AddressInput(saved.getFirstName(), saved.getLastName(), saved.getAddressLine1(),
                    saved.getAddressLine2(), saved.getEmail(), saved.getCity(), saved.getPin(),
                    saved.getPhoneCountryCode(), saved.getPhoneNumber(), saved.getState(), saved.getCountry());
        }
        if (request.address() == null) {
            throw ApiException.badRequest("A delivery address is required");
        }
        if (Boolean.TRUE.equals(request.saveAddress())) {
            Address a = new Address();
            a.setMember(members.getReferenceById(member.getId()));
            AddressInput in = request.address();
            a.setFirstName(in.firstName());
            a.setLastName(in.lastName());
            a.setAddressLine1(in.addressLine1());
            a.setAddressLine2(in.addressLine2());
            a.setEmail(in.email());
            a.setCity(in.city());
            a.setPin(in.pin());
            a.setPhoneCountryCode(in.phoneCountryCode());
            a.setPhoneNumber(in.phoneNumber());
            a.setState(in.state());
            a.setCountry(in.country());
            a.setDefaultAddress(addresses.findByMemberIdOrderByIdAsc(member.getId()).isEmpty());
            addresses.save(a);
        }
        return request.address();
    }

    private static void copyAddress(Order o, AddressInput a) {
        o.setFirstName(a.firstName().trim());
        o.setLastName(a.lastName().trim());
        o.setAddressLine1(a.addressLine1().trim());
        o.setAddressLine2(a.addressLine2() == null || a.addressLine2().isBlank() ? null : a.addressLine2().trim());
        o.setEmail(a.email().trim());
        o.setCity(a.city().trim());
        o.setPin(a.pin());
        o.setPhoneCountryCode(a.phoneCountryCode());
        o.setPhoneNumber(a.phoneNumber());
        o.setState(a.state().trim());
        o.setCountry(a.country().trim());
    }

    OrderDto toDto(Order o) {
        var summaries = catalogMapper.summaries(o.getItems().stream().map(OrderItem::getBook).toList());
        List<OrderItemDto> items = new ArrayList<>();
        for (int i = 0; i < o.getItems().size(); i++) {
            OrderItem oi = o.getItems().get(i);
            items.add(new OrderItemDto(summaries.get(i), oi.getQuantity(), oi.getUnitPrice()));
        }
        int count = o.getItems().stream().mapToInt(OrderItem::getQuantity).sum();
        TotalsDto totals = new TotalsDto(count, o.getPrice(), o.getTax(), o.getDeliveryCharges(), o.getDiscount(),
                o.getGiftPointsRedeemed(), o.getGiftPointsValue(), o.getTotal(), o.getCouponCode());
        AddressInput address = new AddressInput(o.getFirstName(), o.getLastName(), o.getAddressLine1(),
                o.getAddressLine2(), o.getEmail(), o.getCity(), o.getPin(), o.getPhoneCountryCode(),
                o.getPhoneNumber(), o.getState(), o.getCountry());
        return new OrderDto(o.getId(), o.getStatus().name(), items, totals, address, o.getCreatedAt(),
                o.getCancelDeadline(), isCancellable(o), o.getDeliveryBy());
    }
}
