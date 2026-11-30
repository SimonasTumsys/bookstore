package com.bookworm.order;

import com.bookworm.domain.Member;
import com.bookworm.dto.AddressDtos.AddressInput;
import com.bookworm.dto.CartDtos.CartDto;
import com.bookworm.dto.OrderDtos.CheckoutRequest;
import com.bookworm.dto.OrderDtos.OrderDto;
import com.bookworm.dto.OrderDtos.PaymentDto;
import com.bookworm.dto.OrderDtos.PaymentRequest;
import com.bookworm.dto.OrderDtos.ReturnRequest;
import com.bookworm.dto.OrderDtos.ShipmentDto;
import com.bookworm.payment.PaymentService;
import com.bookworm.security.CurrentMember;
import com.bookworm.shipping.ShippingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
@Tag(name = "Order")
public class OrderController {

    private final OrderService orders;
    private final PaymentService payments;
    private final ShippingService shipping;

    public OrderController(OrderService orders, PaymentService payments, ShippingService shipping) {
        this.orders = orders;
        this.payments = payments;
        this.shipping = shipping;
    }

    @GetMapping
    public List<OrderDto> list(@CurrentMember Member member) {
        return orders.list(member);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto checkout(@CurrentMember Member member, @Valid @RequestBody CheckoutRequest request) {
        return orders.checkout(member, request);
    }

    @GetMapping("/{orderId}")
    public OrderDto get(@CurrentMember Member member, @PathVariable Long orderId) {
        return orders.get(member, orderId);
    }

    @PutMapping("/{orderId}")
    public OrderDto modify(@CurrentMember Member member, @PathVariable Long orderId,
            @Valid @RequestBody AddressInput address) {
        return orders.modifyAddress(member, orderId, address);
    }

    @PostMapping("/{orderId}/cancel")
    public OrderDto cancel(@CurrentMember Member member, @PathVariable Long orderId) {
        return orders.cancel(member, orderId);
    }

    @PostMapping("/{orderId}/return")
    public OrderDto requestReturn(@CurrentMember Member member, @PathVariable Long orderId,
            @Valid @RequestBody ReturnRequest request) {
        return orders.requestReturn(member, orderId, request);
    }

    @PostMapping("/{orderId}/buy-again")
    public CartDto buyAgain(@CurrentMember Member member, @PathVariable Long orderId) {
        return orders.buyAgain(member, orderId);
    }

    @PostMapping("/{orderId}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @Tag(name = "Payment")
    public PaymentDto pay(@CurrentMember Member member, @PathVariable Long orderId,
            @Valid @RequestBody PaymentRequest request) {
        return payments.pay(member, orderId, request);
    }

    @GetMapping("/{orderId}/payments/{paymentId}")
    @Tag(name = "Payment")
    public PaymentDto payment(@CurrentMember Member member, @PathVariable Long orderId,
            @PathVariable Long paymentId) {
        return payments.get(member, orderId, paymentId);
    }

    @GetMapping("/{orderId}/shipment")
    @Tag(name = "Shipping")
    public ShipmentDto shipment(@CurrentMember Member member, @PathVariable Long orderId) {
        return shipping.forOrder(member, orderId);
    }
}
