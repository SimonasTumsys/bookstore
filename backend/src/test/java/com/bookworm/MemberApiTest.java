package com.bookworm;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

class MemberApiTest extends AbstractApiTest {

    @Test
    void profileAndGiftPoints() throws Exception {
        getAs(demoToken, "/members/me").andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.entitlements[0]").value("PUBLIC")).andExpect(jsonPath("$.cartItemCount")
                        .value(0));
        getAs(demoToken, "/members/me/gift-points").andExpect(jsonPath("$.balance").value(500))
                .andExpect(jsonPath("$.rupeesPerPoint").value(1));
    }

    @Test
    void addressCrudIsValidatedAndScopedToTheMember() throws Exception {
        getAs(demoToken, "/members/me/addresses").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].city").value("Bengaluru")).andExpect(jsonPath("$[0].isDefault").value(true));
        String created = postAs(demoToken, "/members/me/addresses", ADDRESS.replace("Bengaluru", "Pune"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(created, "$.id")).longValue();
        putAs(demoToken, "/members/me/addresses/" + id, ADDRESS.replace("Bengaluru", "Mumbai"))
                .andExpect(jsonPath("$.city").value("Mumbai"));
        postAs(demoToken, "/members/me/addresses", ADDRESS.replace("560001", "56")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("pin"));
        postAs(demoToken, "/members/me/addresses", ADDRESS.replace("+91", "91")).andExpect(status().isBadRequest());

        // Another registered member cannot see or touch this address.
        String other = otherMemberToken();
        putAs(other, "/members/me/addresses/" + id, ADDRESS).andExpect(status().isNotFound());
        deleteAs(other, "/members/me/addresses/" + id).andExpect(status().isNotFound());
        deleteAs(demoToken, "/members/me/addresses/" + id).andExpect(status().isNoContent());
        deleteAs(demoToken, "/members/me/addresses/" + id).andExpect(status().isNotFound());
    }

    @Test
    void wishlistAddIsIdempotentAndRemoveOfMissingIs404() throws Exception {
        putAs(demoToken, "/members/me/wishlist/7", "").andExpect(status().isNoContent());
        putAs(demoToken, "/members/me/wishlist/7", "").andExpect(status().isNoContent());
        getAs(demoToken, "/members/me/wishlist").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Joy of Minimalism"));
        getAs(demoToken, "/books/7").andExpect(jsonPath("$.inWishlist").value(true));
        deleteAs(demoToken, "/members/me/wishlist/7").andExpect(status().isNoContent());
        deleteAs(demoToken, "/members/me/wishlist/7").andExpect(status().isNotFound());
        putAs(demoToken, "/members/me/wishlist/999", "").andExpect(status().isNotFound());
    }

    @Test
    void followAndUnfollowWriters() throws Exception {
        putAs(demoToken, "/members/me/writers/7", "").andExpect(status().isNoContent());
        getAs(demoToken, "/members/me/writers").andExpect(jsonPath("$[0].name").value("Daniel Reed"))
                .andExpect(jsonPath("$[0].following").value(true));
        getAs(demoToken, "/authors/7").andExpect(jsonPath("$.following").value(true));
        deleteAs(demoToken, "/members/me/writers/7").andExpect(status().isNoContent());
        deleteAs(demoToken, "/members/me/writers/7").andExpect(status().isNotFound());
        putAs(demoToken, "/members/me/writers/999", "").andExpect(status().isNotFound());
    }

    /** A second registered member created directly in the database (the seed only has one login). */
    private String otherMemberToken() throws Exception {
        tx.executeWithoutResult(s -> {
            if (members.findByEmailIgnoreCase("other@bookworm.example").isEmpty()) {
                var m = new com.bookworm.domain.Member();
                m.setEmail("other@bookworm.example");
                m.setPasswordHash(encoder.encode("Other-Pass-2026"));
                m.setFirstName("Other");
                m.setLastName("Member");
                m.setType(com.bookworm.domain.MemberType.REGISTERED);
                m.setRole(com.bookworm.domain.Role.CUSTOMER);
                m.setEntitlements("PUBLIC");
                members.save(m);
            }
        });
        return login("other@bookworm.example", "Other-Pass-2026");
    }

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.security.crypto.password.PasswordEncoder encoder;
}
