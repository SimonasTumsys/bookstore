package com.bookworm;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** Regression tests for the code review findings C1, H1, H2 and M2 (races and the copiesSold counter). */
class OrderConcurrencyTest extends AbstractApiTest {

    private static final int THREADS = 6;

    private int copiesSold(long bookId) throws Exception {
        String body = getAs(demoToken, "/books/" + bookId).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.copiesSold");
    }

    /** Runs the same call on several threads at once and returns the HTTP status codes. */
    private List<Integer> inParallel(Callable<Integer> call) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                return call.call();
            }));
        }
        start.countDown();
        List<Integer> codes = new ArrayList<>();
        for (Future<Integer> f : futures) {
            codes.add(f.get());
        }
        pool.shutdownNow();
        return codes;
    }

    @Test
    void cancellingAPaidOrderGivesTheSoldCopiesBack() throws Exception {
        int before7 = copiesSold(7);
        int before3 = copiesSold(3);
        addToCart(7, 2);
        addToCart(3, 1);
        long id = checkoutSavedAddress();
        postAs(demoToken, "/orders/" + id + "/payments", GOOD_CARD).andExpect(status().isCreated());
        Assertions.assertEquals(before7 + 2, copiesSold(7));
        Assertions.assertEquals(before3 + 1, copiesSold(3));

        postAs(demoToken, "/orders/" + id + "/cancel", "").andExpect(status().isOk());
        Assertions.assertEquals(before7, copiesSold(7));
        Assertions.assertEquals(before3, copiesSold(3));
    }

    @Test
    void aDeclinedPaymentDoesNotChangeTheCounter() throws Exception {
        int before = copiesSold(7);
        addToCart(7, 1);
        long id = checkoutSavedAddress();
        postAs(demoToken, "/orders/" + id + "/payments", GOOD_CARD.replace("4242", "0000"))
                .andExpect(jsonPath("$.status").value("FAILED"));
        Assertions.assertEquals(before, copiesSold(7));
    }

    @Test
    void simultaneousCancelsRestoreGiftPointsExactlyOnce() throws Exception {
        addToCart(7, 1);
        addToCart(3, 1);
        putAs(demoToken, "/cart/gift-points", "{\"points\":200}");
        long id = checkoutSavedAddress();
        postAs(demoToken, "/orders/" + id + "/payments", GOOD_CARD).andExpect(status().isCreated());
        getAs(demoToken, "/members/me/gift-points").andExpect(jsonPath("$.balance").value(300));
        int before7 = copiesSold(7);

        List<Integer> codes = inParallel(() -> postAs(demoToken, "/orders/" + id + "/cancel", "").andReturn()
                .getResponse().getStatus());

        Assertions.assertEquals(1, codes.stream().filter(c -> c == 200).count(), "codes: " + codes);
        Assertions.assertEquals(THREADS - 1, codes.stream().filter(c -> c == 409).count(), "codes: " + codes);
        getAs(demoToken, "/members/me/gift-points").andExpect(jsonPath("$.balance").value(500));
        Assertions.assertEquals(before7 - 1, copiesSold(7));
    }

    @Test
    void simultaneousPaymentsChargeTheOrderOnlyOnce() throws Exception {
        addToCart(7, 1);
        putAs(demoToken, "/cart/gift-points", "{\"points\":100}");
        long id = checkoutSavedAddress();
        int before = copiesSold(7);

        List<Integer> codes = inParallel(() -> postAs(demoToken, "/orders/" + id + "/payments", GOOD_CARD)
                .andReturn().getResponse().getStatus());

        Assertions.assertEquals(1, codes.stream().filter(c -> c == 201).count(), "codes: " + codes);
        Assertions.assertEquals(THREADS - 1, codes.stream().filter(c -> c == 409).count(), "codes: " + codes);
        getAs(demoToken, "/members/me/gift-points").andExpect(jsonPath("$.balance").value(400));
        getAs(demoToken, "/orders/" + id + "/shipment").andExpect(status().isOk());
        Assertions.assertEquals(1, payments.findByOrderIdOrderByIdAsc(id).size());
        Assertions.assertEquals(before + 1, copiesSold(7));
        getAs(demoToken, "/orders").andExpect(jsonPath("$", hasSize(2)));
    }
}
