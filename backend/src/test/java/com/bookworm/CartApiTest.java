package com.bookworm;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class CartApiTest extends AbstractApiTest {

    @Test
    void emptyCartHasZeroTotals() throws Exception {
        getAs(demoToken, "/cart").andExpect(status().isOk()).andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.totals.total").value(0.0)).andExpect(jsonPath("$.totals.deliveryCharges")
                        .value(0.0));
    }

    @Test
    void totalsApplyTwelvePercentTaxAndFreeDeliveryFromThreeHundred() throws Exception {
        // Wireframe 04: books 149 + 359 = 508, tax 12% = 60.96, delivery free.
        addToCart(7, 1);
        addToCart(3, 1);
        getAs(demoToken, "/cart").andExpect(jsonPath("$.totals.itemCount").value(2))
                .andExpect(jsonPath("$.totals.price").value(508.0)).andExpect(jsonPath("$.totals.tax").value(60.96))
                .andExpect(jsonPath("$.totals.deliveryCharges").value(0.0))
                .andExpect(jsonPath("$.totals.total").value(568.96))
                .andExpect(jsonPath("$.items[0].lineTotal").value(149.0));
    }

    @Test
    void smallOrdersPayFortyRupeesDelivery() throws Exception {
        addToCart(8, 1);
        getAs(demoToken, "/cart").andExpect(jsonPath("$.totals.price").value(99.0))
                .andExpect(jsonPath("$.totals.tax").value(11.88)).andExpect(jsonPath("$.totals.deliveryCharges")
                        .value(40.0)).andExpect(jsonPath("$.totals.total").value(150.88));
    }

    @Test
    void addingTheSameBookIncrementsAndQuantityIsCappedAtTen() throws Exception {
        addToCart(7, 1);
        addToCart(7, 2);
        getAs(demoToken, "/cart").andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].quantity").value(3));
        addToCart(7, 10);
        getAs(demoToken, "/cart").andExpect(jsonPath("$.items[0].quantity").value(10));
        getAs(demoToken, "/members/me").andExpect(jsonPath("$.cartItemCount").value(10));
    }

    @Test
    void stepperUpdatesAndRemoveWorks() throws Exception {
        addToCart(7, 1);
        putAs(demoToken, "/cart/items/7", "{\"quantity\":4}").andExpect(jsonPath("$.items[0].quantity").value(4))
                .andExpect(jsonPath("$.totals.price").value(596.0));
        putAs(demoToken, "/cart/items/7", "{\"quantity\":0}").andExpect(status().isBadRequest());
        putAs(demoToken, "/cart/items/7", "{\"quantity\":11}").andExpect(status().isBadRequest());
        putAs(demoToken, "/cart/items/1", "{\"quantity\":2}").andExpect(status().isNotFound());
        deleteAs(demoToken, "/cart/items/7").andExpect(jsonPath("$.items", hasSize(0)));
        deleteAs(demoToken, "/cart/items/7").andExpect(status().isNotFound());
    }

    @Test
    void addingUnknownBookOrInvalidBodyFails() throws Exception {
        postAs(demoToken, "/cart/items", "{\"bookId\":999}").andExpect(status().isNotFound());
        postAs(demoToken, "/cart/items", "{}").andExpect(status().isBadRequest());
        postAs(demoToken, "/cart/items", "{\"bookId\":1,\"quantity\":11}").andExpect(status().isBadRequest());
        postAs(demoToken, "/cart/items", "{\"bookId\":1,\"unexpected\":true}").andExpect(status().isBadRequest());
    }

    @Test
    void flatCouponNeedsMinimumOrderAndIsCaseInsensitive() throws Exception {
        addToCart(7, 1);
        addToCart(3, 1);
        putAs(demoToken, "/cart/coupon", "{\"code\":\"welcome100\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.discount").value(100.0))
                .andExpect(jsonPath("$.totals.couponCode").value("WELCOME100"))
                .andExpect(jsonPath("$.totals.total").value(468.96));
        deleteAs(demoToken, "/cart/items/3");
        getAs(demoToken, "/cart").andExpect(jsonPath("$.totals.discount").value(0.0))
                .andExpect(jsonPath("$.totals.couponCode").doesNotExist());
    }

    @Test
    void percentCouponIsCappedAndInvalidCouponsAreRejected() throws Exception {
        addToCart(8, 1);
        putAs(demoToken, "/cart/coupon", "{\"code\":\"READ10\"}").andExpect(jsonPath("$.totals.discount").value(9.9));
        putAs(demoToken, "/cart/coupon", "{\"code\":\"WELCOME100\"}").andExpect(status().isBadRequest());
        putAs(demoToken, "/cart/coupon", "{\"code\":\"NOPE123\"}").andExpect(status().isNotFound());
        putAs(demoToken, "/cart/coupon", "{\"code\":\"a b\"}").andExpect(status().isBadRequest());
        deleteAs(demoToken, "/cart/coupon").andExpect(jsonPath("$.totals.discount").value(0.0));
    }

    @Test
    void giftPointsAreCappedByBalanceAndPayableAmountAndDoNotChangeTheBalanceYet() throws Exception {
        addToCart(7, 1);
        addToCart(3, 1);
        putAs(demoToken, "/cart/gift-points", "{\"points\":100}").andExpect(jsonPath("$.totals.giftPointsRedeemed")
                .value(100)).andExpect(jsonPath("$.totals.giftPointsValue").value(100.0))
                .andExpect(jsonPath("$.totals.total").value(468.96));
        // Balance is 500, so 9999 is capped to 500.
        putAs(demoToken, "/cart/gift-points", "{\"points\":9999}").andExpect(jsonPath("$.totals.giftPointsRedeemed")
                .value(500)).andExpect(jsonPath("$.totals.total").value(68.96));
        getAs(demoToken, "/members/me/gift-points").andExpect(jsonPath("$.balance").value(500));
        putAs(demoToken, "/cart/gift-points", "{\"points\":-1}").andExpect(status().isBadRequest());
        putAs(demoToken, "/cart/gift-points", "{\"points\":0}").andExpect(jsonPath("$.totals.giftPointsRedeemed")
                .value(0));
    }

    @Test
    void giftPointsCannotExceedThePayableAmount() throws Exception {
        addToCart(8, 1); // payable 150.88, so at most 150 points are used
        putAs(demoToken, "/cart/gift-points", "{\"points\":400}").andExpect(jsonPath("$.totals.giftPointsRedeemed")
                .value(150)).andExpect(jsonPath("$.totals.total").value(0.88));
    }

    @Test
    void clearEmptiesItemsCouponAndPoints() throws Exception {
        addToCart(7, 1);
        addToCart(3, 1);
        putAs(demoToken, "/cart/coupon", "{\"code\":\"READ10\"}");
        putAs(demoToken, "/cart/gift-points", "{\"points\":50}");
        deleteAs(demoToken, "/cart").andExpect(status().isNoContent());
        getAs(demoToken, "/cart").andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.totals.giftPointsRedeemed").value(0))
                .andExpect(jsonPath("$.totals.discount").value(0.0));
    }

    @Test
    void cartsAreIsolatedPerMember() throws Exception {
        addToCart(7, 1);
        getAs(guestToken(), "/cart").andExpect(status().isUnauthorized());
        getAs(demoToken, "/cart").andExpect(jsonPath("$.items", hasSize(1)));
    }
}
