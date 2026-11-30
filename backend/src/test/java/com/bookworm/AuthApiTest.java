package com.bookworm;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AuthApiTest extends AbstractApiTest {

    @Test
    void loginSucceedsAndReturnsMemberWithoutPasswordData() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + DEMO_EMAIL + "\",\"password\":\"" + DEMO_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.member.type").value("REGISTERED"))
                .andExpect(jsonPath("$.member.giftPoints").value(500))
                .andExpect(jsonPath("$.member.passwordHash").doesNotExist());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameGenericError() throws Exception {
        String wrong = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + DEMO_EMAIL + "\",\"password\":\"not-the-password\"}"))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        String unknown = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@bookworm.example\",\"password\":\"not-the-password\"}"))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals(wrong, unknown);
    }

    @Test
    void repeatedFailuresLockTheEmailEvenForTheCorrectPassword() throws Exception {
        String email = "lockout@bookworm.example";
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"" + email + "\",\"password\":\"wrong-password\"}"))
                    .andExpect(status().isUnauthorized());
        }
        // Lock applies per email: the demo account is unaffected, the locked email stays rejected.
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + DEMO_PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + DEMO_EMAIL + "\",\"password\":\"" + DEMO_PASSWORD + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void invalidLoginBodyReturnsFieldErrorsWithoutInternals() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nope\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(2)))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());
    }

    @Test
    void malformedJsonIsRejectedGenerically() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or invalid request body"));
    }

    @Test
    void guestSessionCanBrowseButNotUseCartOrOrders() throws Exception {
        String guest = guestToken();
        getAs(guest, "/members/me").andExpect(status().isOk()).andExpect(jsonPath("$.type").value("GUEST"));
        getAs(guest, "/books/home").andExpect(status().isOk());
        getAs(guest, "/cart").andExpect(status().isUnauthorized());
        getAs(guest, "/orders").andExpect(status().isUnauthorized());
        getAs(guest, "/members/me/wishlist").andExpect(status().isUnauthorized());
        postAs(guest, "/cart/items", "{\"bookId\":1}").andExpect(status().isUnauthorized());
        postAs(guest, "/books/1/reviews", "{\"text\":\"hi\",\"stars\":5}").andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointsRequireAValidToken() throws Exception {
        mvc.perform(get("/api/v1/cart")).andExpect(status().isUnauthorized());
        getAs("not-a-real-token", "/cart").andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/books")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/categories")).andExpect(status().isOk());
    }

    @Test
    void logoutInvalidatesTheToken() throws Exception {
        String token = login(DEMO_EMAIL, DEMO_PASSWORD);
        getAs(token, "/cart").andExpect(status().isOk());
        postAs(token, "/auth/logout", "").andExpect(status().isNoContent());
        getAs(token, "/cart").andExpect(status().isUnauthorized());
    }

    @Test
    void corsAllowsOnlyTheLocalFrontendOrigins() throws Exception {
        mvc.perform(options("/api/v1/auth/login").header("Origin", "http://127.0.0.1:5173")
                .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:5173"));
        mvc.perform(options("/api/v1/auth/login").header("Origin", "http://evil.example")
                .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void unknownRoutesAndWrongMethodsDoNotLeakDetails() throws Exception {
        mvc.perform(get("/api/v1/nope")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", not(containsString("Exception"))));
        mvc.perform(post("/api/v1/categories")).andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Request not allowed"));
    }
}
