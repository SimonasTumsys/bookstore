package com.bookworm;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.bookworm.domain.Member;
import com.bookworm.domain.Order;
import com.bookworm.domain.OrderStatus;
import com.bookworm.repository.AddressRepository;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.CartItemRepository;
import com.bookworm.repository.MemberRepository;
import com.bookworm.repository.OrderRepository;
import com.bookworm.repository.PaymentRepository;
import com.bookworm.repository.ShipmentRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Shared helpers. The in-memory database is shared by every test class, so each test starts by restoring the demo
 * member (cart, points) and removing orders created by earlier tests. The seeded past order (id 1) is kept.
 */
// Known demo password for the test run only; the rest of the configuration comes from the main application.properties.
@SpringBootTest(properties = "bookworm.demo-password=Test-Demo-Pass-2026")
@AutoConfigureMockMvc
public abstract class AbstractApiTest {

    protected static final String DEMO_EMAIL = "demo@bookworm.example";
    protected static final String DEMO_PASSWORD = "Test-Demo-Pass-2026";
    protected static final String ADDRESS = """
            {"firstName":"Asha","lastName":"Rao","addressLine1":"12 MG Road","email":"asha@example.com",
             "city":"Bengaluru","pin":"560001","phoneCountryCode":"+91","phoneNumber":"9876543210",
             "state":"Karnataka","country":"India"}""";
    protected static final String GOOD_CARD = """
            {"method":"CREDIT_CARD","cardNumber":"4111-1111-1111-4242","nameOnCard":"Asha Rao","cvv":"123",
             "expiry":"12/2035"}""";

    @Autowired protected MockMvc mvc;
    @Autowired protected MemberRepository members;
    @Autowired protected OrderRepository orders;
    @Autowired protected PaymentRepository payments;
    @Autowired protected ShipmentRepository shipments;
    @Autowired protected CartItemRepository cartItems;
    @Autowired protected AddressRepository addresses;
    @Autowired protected BookRepository books;
    @Autowired protected TransactionTemplate tx;

    protected String demoToken;

    @BeforeEach
    void resetDemoState() throws Exception {
        tx.executeWithoutResult(status -> {
            Member demo = members.findByEmailIgnoreCase(DEMO_EMAIL).orElseThrow();
            cartItems.deleteByMemberId(demo.getId());
            demo.setCouponCode(null);
            demo.setGiftPointsRedeemed(0);
            demo.setGiftPoints(500);
            demo.getWishlist().clear();
            demo.getFollowedAuthors().clear();
            addresses.deleteAll(addresses.findByMemberIdOrderByIdAsc(demo.getId()).stream()
                    .filter(a -> a.getId() != 1L).toList());
            books.findById(7L).orElseThrow().setCopiesSold(145);
            for (Order o : orders.findByMemberIdOrderByCreatedAtDesc(demo.getId())) {
                if (o.getId() == 1L) {
                    o.setStatus(OrderStatus.DELIVERED);
                    continue;
                }
                payments.deleteAll(payments.findByOrderIdOrderByIdAsc(o.getId()));
                shipments.findByOrderId(o.getId()).ifPresent(shipments::delete);
                orders.delete(o);
            }
            shipments.findByOrderId(1L).ifPresent(s -> {
                s.setStatus(com.bookworm.domain.ShipmentStatus.DELIVERED);
                s.setReturnShipmentRequested(false);
            });
        });
        demoToken = login(DEMO_EMAIL, DEMO_PASSWORD);
    }

    protected String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    protected String guestToken() throws Exception {
        String body = mvc.perform(post("/api/v1/auth/guest")).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    protected MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }

    protected ResultActions getAs(String token, String path) throws Exception {
        return mvc.perform(as(token, get("/api/v1" + path)));
    }

    protected ResultActions postAs(String token, String path, String json) throws Exception {
        return mvc.perform(as(token, post("/api/v1" + path)).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions putAs(String token, String path, String json) throws Exception {
        return mvc.perform(as(token, put("/api/v1" + path)).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions deleteAs(String token, String path) throws Exception {
        return mvc.perform(as(token, delete("/api/v1" + path)));
    }

    protected void addToCart(long bookId, int quantity) throws Exception {
        postAs(demoToken, "/cart/items", "{\"bookId\":" + bookId + ",\"quantity\":" + quantity + "}");
    }

    /** Checks out the current cart with the saved demo address and returns the order id. */
    protected long checkoutSavedAddress() throws Exception {
        String body = postAs(demoToken, "/orders", "{\"savedAddressId\":1}").andReturn().getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    protected long confirmedOrder() throws Exception {
        addToCart(7, 1);
        addToCart(3, 1);
        long id = checkoutSavedAddress();
        postAs(demoToken, "/orders/" + id + "/payments", GOOD_CARD);
        return id;
    }

    protected void setCancelDeadline(long orderId, Instant deadline) {
        tx.executeWithoutResult(s -> orders.findById(orderId).orElseThrow().setCancelDeadline(deadline));
    }
}
