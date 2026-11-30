package com.bookworm;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookworm.domain.OrderStatus;
import com.bookworm.domain.PaymentStatus;
import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class OrderPaymentApiTest extends AbstractApiTest {

    @Test
    void seededPastOrderPowersMyOrdersAndBuyItAgain() throws Exception {
        getAs(demoToken, "/orders").andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].status").value("DELIVERED")).andExpect(jsonPath("$[0].items", hasSize(2)));
        postAs(demoToken, "/orders/1/buy-again", "").andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2))).andExpect(jsonPath("$.totals.price").value(508.0));
    }

    @Test
    void checkoutWithEmptyCartOrWithoutAddressIsRejected() throws Exception {
        postAs(demoToken, "/orders", "{\"savedAddressId\":1}").andExpect(status().isBadRequest());
        addToCart(7, 1);
        postAs(demoToken, "/orders", "{}").andExpect(status().isBadRequest());
        postAs(demoToken, "/orders", "{\"savedAddressId\":999}").andExpect(status().isNotFound());
        postAs(demoToken, "/orders", "{\"address\":" + ADDRESS.replace("560001", "1") + "}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void checkoutSnapshotsServerSideTotalsAndSetsTheCancelDeadline() throws Exception {
        addToCart(7, 1);
        addToCart(3, 1);
        putAs(demoToken, "/cart/coupon", "{\"code\":\"WELCOME100\"}");
        putAs(demoToken, "/cart/gift-points", "{\"points\":200}");
        // Client supplied amounts are ignored: unknown fields are rejected outright.
        postAs(demoToken, "/orders", "{\"savedAddressId\":1,\"total\":1}").andExpect(status().isBadRequest());
        postAs(demoToken, "/orders", "{\"address\":" + ADDRESS + ",\"saveAddress\":true}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.totals.total").value(268.96))
                .andExpect(jsonPath("$.totals.discount").value(100.0))
                .andExpect(jsonPath("$.totals.giftPointsRedeemed").value(200))
                .andExpect(jsonPath("$.cancellable").value(false))
                .andExpect(jsonPath("$.deliveryAddress.city").value("Bengaluru"));
        getAs(demoToken, "/members/me/addresses").andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void successfulPaymentConfirmsTheOrderDeductsPointsClearsTheCartAndCreatesAShipment() throws Exception {
        addToCart(7, 1);
        addToCart(3, 1);
        putAs(demoToken, "/cart/coupon", "{\"code\":\"WELCOME100\"}");
        putAs(demoToken, "/cart/gift-points", "{\"points\":200}");
        long id = checkoutSavedAddress();

        String body = postAs(demoToken, "/orders/" + id + "/payments", GOOD_CARD).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUCCESS")).andExpect(jsonPath("$.amount").value(268.96))
                .andExpect(jsonPath("$.maskedInstrument").value("XXXX-XXXX-XXXX-4242"))
                .andExpect(content().string(not(containsString("4111"))))
                .andExpect(content().string(not(containsString("123")))).andReturn().getResponse()
                .getContentAsString();
        long paymentId = ((Number) JsonPath.read(body, "$.id")).longValue();

        getAs(demoToken, "/orders/" + id).andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.cancellable").value(true));
        getAs(demoToken, "/members/me/gift-points").andExpect(jsonPath("$.balance").value(300));
        getAs(demoToken, "/cart").andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.totals.giftPointsRedeemed").value(0));
        getAs(demoToken, "/orders/" + id + "/shipment").andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.rate").value(0.0));
        getAs(demoToken, "/orders/" + id + "/payments/" + paymentId).andExpect(jsonPath("$.status")
                .value("SUCCESS"));
        getAs(demoToken, "/books/7").andExpect(jsonPath("$.copiesSold").value(146));
    }

    @Test
    void paymentBodiesNeverPersistCardDetails() throws Exception {
        addToCart(7, 1);
        long id = checkoutSavedAddress();
        postAs(demoToken, "/orders/" + id + "/payments", GOOD_CARD).andExpect(status().isCreated());
        var stored = payments.findByOrderIdOrderByIdAsc(id).get(0);
        org.junit.jupiter.api.Assertions.assertEquals("XXXX-XXXX-XXXX-4242", stored.getMaskedInstrument());
        org.junit.jupiter.api.Assertions.assertFalse(stored.toString().contains("4111"));
        var fields = java.util.Arrays.stream(com.bookworm.domain.Payment.class.getDeclaredFields())
                .map(java.lang.reflect.Field::getName).toList();
        org.junit.jupiter.api.Assertions.assertTrue(java.util.Collections.disjoint(fields,
                java.util.List.of("cardNumber", "cvv", "expiry", "nameOnCard")));
    }

    @Test
    void cardEndingInZerosIsDeclinedAndTheOrderStaysPending() throws Exception {
        addToCart(7, 1);
        putAs(demoToken, "/cart/gift-points", "{\"points\":50}");
        long id = checkoutSavedAddress();
        postAs(demoToken, "/orders/" + id + "/payments", GOOD_CARD.replace("4242", "0000"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("FAILED"));
        getAs(demoToken, "/orders/" + id).andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
        getAs(demoToken, "/members/me/gift-points").andExpect(jsonPath("$.balance").value(500));
        getAs(demoToken, "/cart").andExpect(jsonPath("$.items", hasSize(1)));
        // A retry with a good card still works.
        postAs(demoToken, "/orders/" + id + "/payments", GOOD_CARD).andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    @Test
    void paymentInputIsValidatedPerMethod() throws Exception {
        addToCart(7, 1);
        long id = checkoutSavedAddress();
        String path = "/orders/" + id + "/payments";
        postAs(demoToken, path, "{}").andExpect(status().isBadRequest());
        postAs(demoToken, path, "{\"method\":\"CREDIT_CARD\"}").andExpect(status().isBadRequest());
        postAs(demoToken, path, GOOD_CARD.replace("12/2035", "01/2020")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Card has expired"));
        postAs(demoToken, path, GOOD_CARD.replace("4111-1111-1111-4242", "1234")).andExpect(status().isBadRequest());
        postAs(demoToken, path, GOOD_CARD.replace("123", "12")).andExpect(status().isBadRequest());
        postAs(demoToken, path, "{\"method\":\"UPI\"}").andExpect(status().isBadRequest());
        postAs(demoToken, path, "{\"method\":\"UPI\",\"upiId\":\"not valid\"}").andExpect(status().isBadRequest());
        postAs(demoToken, path, "{\"method\":\"WALLET\"}").andExpect(status().isBadRequest());
        postAs(demoToken, path, "{\"method\":\"BITCOIN\"}").andExpect(status().isBadRequest());
        postAs(demoToken, path, "{\"method\":\"UPI\",\"upiId\":\"asha@okbank\"}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.maskedInstrument").value("****@okbank"));
    }

    @Test
    void walletPaymentWorks() throws Exception {
        addToCart(8, 1);
        long id = checkoutSavedAddress();
        postAs(demoToken, "/orders/" + id + "/payments", "{\"method\":\"WALLET\",\"walletId\":\"w-1\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.maskedInstrument").value("WALLET-****"));
    }

    @Test
    void payingTwiceOrPayingSomeoneElsesOrderIsRejected() throws Exception {
        long id = confirmedOrder();
        postAs(demoToken, "/orders/" + id + "/payments", GOOD_CARD).andExpect(status().isConflict());
        getAs(guestToken(), "/orders/" + id).andExpect(status().isUnauthorized());
        postAs(demoToken, "/orders/9999/payments", GOOD_CARD).andExpect(status().isNotFound());
    }

    @Test
    void cancelWithinFortyEightHoursRefundsAndRestoresGiftPoints() throws Exception {
        addToCart(7, 1);
        addToCart(3, 1);
        putAs(demoToken, "/cart/gift-points", "{\"points\":200}");
        long id = checkoutSavedAddress();
        postAs(demoToken, "/orders/" + id + "/payments", GOOD_CARD);
        getAs(demoToken, "/members/me/gift-points").andExpect(jsonPath("$.balance").value(300));

        postAs(demoToken, "/orders/" + id + "/cancel", "").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED")).andExpect(jsonPath("$.cancellable").value(false));
        getAs(demoToken, "/members/me/gift-points").andExpect(jsonPath("$.balance").value(500));
        org.junit.jupiter.api.Assertions.assertEquals(PaymentStatus.REFUNDED,
                payments.findByOrderIdOrderByIdAsc(id).get(0).getStatus());
        postAs(demoToken, "/orders/" + id + "/cancel", "").andExpect(status().isConflict());
    }

    @Test
    void cancelAfterTheDeadlineIsRejected() throws Exception {
        long id = confirmedOrder();
        setCancelDeadline(id, Instant.now().minus(Duration.ofMinutes(1)));
        getAs(demoToken, "/orders/" + id).andExpect(jsonPath("$.cancellable").value(false));
        postAs(demoToken, "/orders/" + id + "/cancel", "").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Order can no longer be cancelled"));
        getAs(demoToken, "/orders/" + id).andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void cancelDeadlineIsFortyEightHoursAfterPurchase() throws Exception {
        long id = confirmedOrder();
        String body = getAs(demoToken, "/orders/" + id).andReturn().getResponse().getContentAsString();
        Instant created = Instant.parse(JsonPath.read(body, "$.createdAt"));
        Instant deadline = Instant.parse(JsonPath.read(body, "$.cancelDeadline"));
        org.junit.jupiter.api.Assertions.assertEquals(Duration.ofHours(48), Duration.between(created, deadline));
    }

    @Test
    void cannotCancelAPendingOrder() throws Exception {
        addToCart(7, 1);
        long id = checkoutSavedAddress();
        postAs(demoToken, "/orders/" + id + "/cancel", "").andExpect(status().isConflict());
    }

    @Test
    void returnsAreOnlyAllowedForDeliveredOrders() throws Exception {
        long confirmed = confirmedOrder();
        postAs(demoToken, "/orders/" + confirmed + "/return", "{\"reason\":\"Changed my mind\"}")
                .andExpect(status().isConflict());
        postAs(demoToken, "/orders/1/return", "{\"reason\":\"\"}").andExpect(status().isBadRequest());
        postAs(demoToken, "/orders/1/return", "{\"reason\":\"Damaged cover\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURN_REQUESTED"));
        getAs(demoToken, "/orders/1/shipment").andExpect(jsonPath("$.status").value("RETURN_SHIPMENT"))
                .andExpect(jsonPath("$.returnShipmentRequested").value(true));
        postAs(demoToken, "/orders/1/return", "{\"reason\":\"again\"}").andExpect(status().isConflict());
    }

    @Test
    void modifyAddressWorksUntilShipped() throws Exception {
        long id = confirmedOrder();
        putAs(demoToken, "/orders/" + id, ADDRESS.replace("Bengaluru", "Chennai")).andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryAddress.city").value("Chennai"));
        putAs(demoToken, "/orders/1", ADDRESS).andExpect(status().isConflict());
        putAs(demoToken, "/orders/" + id, ADDRESS.replace("560001", "5")).andExpect(status().isBadRequest());
    }

    @Test
    void ordersBelongToTheirOwnerOnly() throws Exception {
        long id = confirmedOrder();
        tx.executeWithoutResult(s -> {
            if (members.findByEmailIgnoreCase("intruder@bookworm.example").isEmpty()) {
                var m = new com.bookworm.domain.Member();
                m.setEmail("intruder@bookworm.example");
                m.setPasswordHash(encoder.encode("Intruder-Pass-2026"));
                m.setFirstName("In");
                m.setLastName("Truder");
                m.setType(com.bookworm.domain.MemberType.REGISTERED);
                m.setRole(com.bookworm.domain.Role.CUSTOMER);
                m.setEntitlements("PUBLIC");
                members.save(m);
            }
        });
        String intruder = login("intruder@bookworm.example", "Intruder-Pass-2026");
        getAs(intruder, "/orders").andExpect(jsonPath("$", hasSize(0)));
        getAs(intruder, "/orders/" + id).andExpect(status().isNotFound());
        postAs(intruder, "/orders/" + id + "/cancel", "").andExpect(status().isNotFound());
        postAs(intruder, "/orders/" + id + "/payments", GOOD_CARD).andExpect(status().isNotFound());
        postAs(intruder, "/orders/" + id + "/buy-again", "").andExpect(status().isNotFound());
        getAs(intruder, "/orders/" + id + "/shipment").andExpect(status().isNotFound());
    }

    @Test
    void shippingEstimateAppliesRateRulesAndValidatesInput() throws Exception {
        mvc.perform(get("/api/v1/shipping/estimate?pin=560001&subtotal=100")).andExpect(status().isOk())
                .andExpect(jsonPath("$.rate").value(40.0));
        mvc.perform(get("/api/v1/shipping/estimate?pin=560001&subtotal=300")).andExpect(jsonPath("$.rate").value(0.0));
        mvc.perform(get("/api/v1/shipping/estimate?pin=12&subtotal=100")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/shipping/estimate?pin=560001")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/shipping/estimate?pin=560001&subtotal=-5")).andExpect(status().isBadRequest());
    }

    @Test
    void orderStatusEnumMatchesTheOpenApiSpec() {
        org.junit.jupiter.api.Assertions.assertEquals(java.util.List.of("PENDING_PAYMENT", "CONFIRMED", "SHIPPED",
                "DELIVERED", "CANCELLED", "RETURN_REQUESTED", "RETURNED"),
                java.util.Arrays.stream(OrderStatus.values()).map(Enum::name).toList());
    }

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.security.crypto.password.PasswordEncoder encoder;
}
