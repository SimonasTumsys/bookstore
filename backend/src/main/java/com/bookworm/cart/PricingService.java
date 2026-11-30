package com.bookworm.cart;

import com.bookworm.domain.Coupon;
import com.bookworm.domain.CouponType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

/**
 * All money rules in one place (see docs/data-model.md): tax 12%, free delivery from 300 else 40, coupon
 * discount capped at the subtotal, gift points worth 1 INR each capped at the payable amount.
 */
@Service
public class PricingService {

    public static final BigDecimal TAX_RATE = new BigDecimal("0.12");
    public static final BigDecimal FREE_DELIVERY_FROM = new BigDecimal("300.00");
    public static final BigDecimal DELIVERY_CHARGE = new BigDecimal("40.00");

    private final Clock clock;

    public PricingService(Clock clock) {
        this.clock = clock;
    }

    public record Pricing(BigDecimal price, BigDecimal tax, BigDecimal deliveryCharges, BigDecimal discount,
            int giftPointsRedeemed, BigDecimal giftPointsValue, BigDecimal total) {
    }

    /**
     * @param subtotal items total
     * @param coupon applied coupon or null; an invalid coupon contributes no discount
     * @param requestedPoints points the member asked to redeem
     * @param balance points the member owns
     */
    public Pricing price(BigDecimal subtotal, Coupon coupon, int requestedPoints, int balance) {
        BigDecimal price = money(subtotal);
        BigDecimal tax = price.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal delivery = price.signum() == 0 || price.compareTo(FREE_DELIVERY_FROM) >= 0
                ? BigDecimal.ZERO.setScale(2) : DELIVERY_CHARGE;
        BigDecimal discount = couponDiscount(coupon, price);
        BigDecimal payable = price.add(tax).add(delivery).subtract(discount).max(BigDecimal.ZERO);
        int points = Math.max(0, Math.min(Math.min(requestedPoints, balance), payable.intValue()));
        BigDecimal pointsValue = money(BigDecimal.valueOf(points));
        BigDecimal total = payable.subtract(pointsValue).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        return new Pricing(price, tax, delivery, discount, points, pointsValue, total);
    }

    /** True if the coupon can be applied to this subtotal today. */
    public boolean isApplicable(Coupon coupon, BigDecimal subtotal) {
        if (coupon == null || !coupon.isActive()) {
            return false;
        }
        if (coupon.getExpiresOn() != null && coupon.getExpiresOn().isBefore(LocalDate.now(clock))) {
            return false;
        }
        return subtotal.compareTo(coupon.getMinOrder()) >= 0;
    }

    private BigDecimal couponDiscount(Coupon coupon, BigDecimal price) {
        if (!isApplicable(coupon, price)) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal raw = coupon.getType() == CouponType.PERCENT
                ? price.multiply(coupon.getDiscountValue()).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP)
                : coupon.getDiscountValue();
        return money(raw.min(price));
    }

    private static BigDecimal money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
