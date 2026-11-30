package com.bookworm.shipping;

import com.bookworm.cart.PricingService;
import com.bookworm.domain.BookFormat;
import com.bookworm.domain.Member;
import com.bookworm.dto.OrderDtos.ShipmentDto;
import com.bookworm.dto.OrderDtos.ShippingEstimateDto;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.OrderRepository;
import com.bookworm.repository.ShipmentRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ShippingService {

    private final ShipmentRepository shipments;
    private final OrderRepository orders;
    private final DeliveryService delivery;

    public ShippingService(ShipmentRepository shipments, OrderRepository orders, DeliveryService delivery) {
        this.shipments = shipments;
        this.orders = orders;
        this.delivery = delivery;
    }

    /** Shipping rate calculation and approximate delivery time. The pin is validated by the controller. */
    public ShippingEstimateDto estimate(BigDecimal subtotal) {
        BigDecimal rate = subtotal.signum() == 0 || subtotal.compareTo(PricingService.FREE_DELIVERY_FROM) >= 0
                ? BigDecimal.ZERO.setScale(2) : PricingService.DELIVERY_CHARGE;
        return new ShippingEstimateDto(rate, delivery.deliveryDate(BookFormat.PAPERBACK));
    }

    public ShipmentDto forOrder(Member member, Long orderId) {
        orders.findByIdAndMemberId(orderId, member.getId()).orElseThrow(() -> ApiException.notFound("Order not found"));
        return shipments.findByOrderId(orderId)
                .map(s -> new ShipmentDto(orderId, s.getStatus().name(), s.getRate(), s.getEstimatedDelivery(),
                        s.isReturnShipmentRequested()))
                .orElseThrow(() -> ApiException.notFound("Shipment not found"));
    }
}
