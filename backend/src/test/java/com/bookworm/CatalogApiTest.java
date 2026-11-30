package com.bookworm;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class CatalogApiTest extends AbstractApiTest {

    @Test
    void seedLoadsNineBooksAndTheDemoMember() throws Exception {
        mvc.perform(get("/api/v1/books?size=50")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(9));
        getAs(demoToken, "/members/me").andExpect(jsonPath("$.email").value(DEMO_EMAIL))
                .andExpect(jsonPath("$.firstName").value("Asha"));
    }

    @Test
    void categoriesMatchTheWireframeSidebar() throws Exception {
        mvc.perform(get("/api/v1/categories")).andExpect(jsonPath("$", hasSize(19)))
                .andExpect(jsonPath("$[0].name").value("Romance"))
                .andExpect(jsonPath("$[18].name").value("Language Learning"))
                .andExpect(jsonPath("$[10].slug").value("children-s"))
                .andExpect(jsonPath("$[12].slug").value("comics-and-graphic-novels"));
    }

    @Test
    void homeSectionsHaveThreeBooksEach() throws Exception {
        mvc.perform(get("/api/v1/books/home")).andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendedForYou", hasSize(3)))
                .andExpect(jsonPath("$.bestsellersThisMonth[*].title",
                        contains("The Midnight Hour", "Beneath the Stars", "The Final Frontier")))
                .andExpect(jsonPath("$.newLaunches[*].title",
                        contains("Joy of Minimalism", "The Vanishing House", "The Lost Kitten")));
    }

    @Test
    void recommendationsUseOrderHistoryAndExcludeBoughtBooks() throws Exception {
        // The seeded past order contains books 3 and 7, so neither may be recommended.
        getAs(demoToken, "/books/home").andExpect(jsonPath("$.recommendedForYou[*].id", not(hasItem(3))))
                .andExpect(jsonPath("$.recommendedForYou[*].id", not(hasItem(7))))
                .andExpect(jsonPath("$.recommendedForYou[*].title", hasItem("The Art of Focus")));
    }

    @Test
    void searchMatchesTitleAndAuthor() throws Exception {
        mvc.perform(get("/api/v1/books?q=minimalism")).andExpect(jsonPath("$.content[0].title")
                .value("Joy of Minimalism"));
        mvc.perform(get("/api/v1/books?q=Laura")).andExpect(jsonPath("$.content[0].title")
                .value("The Final Frontier"));
    }

    @Test
    void filtersByCategoryFormatLanguageAndPrice() throws Exception {
        mvc.perform(get("/api/v1/books?category=mystery")).andExpect(jsonPath("$.content[*].title",
                containsInAnyOrder("The Midnight Hour", "The Vanishing House")));
        mvc.perform(get("/api/v1/books?format=EBOOK")).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/v1/books?language=english")).andExpect(jsonPath("$.totalElements").value(9));
        mvc.perform(get("/api/v1/books?language=french")).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/v1/books?minPrice=300&maxPrice=400")).andExpect(jsonPath("$.content[*].price",
                not(hasItem(499.0))));
    }

    @Test
    void sortsByPriceNewestAndRating() throws Exception {
        mvc.perform(get("/api/v1/books?sort=price_asc&size=2")).andExpect(jsonPath("$.content[0].price").value(99.0))
                .andExpect(jsonPath("$.content[1].price").value(149.0));
        mvc.perform(get("/api/v1/books?sort=price_desc&size=1")).andExpect(jsonPath("$.content[0].price")
                .value(499.0));
        mvc.perform(get("/api/v1/books?sort=newest&size=1")).andExpect(jsonPath("$.content[0].title")
                .value("Joy of Minimalism"));
        mvc.perform(get("/api/v1/books?sort=rating&size=3")).andExpect(jsonPath("$.content", hasSize(3)));
    }

    @Test
    void paginationReportsTotals() throws Exception {
        mvc.perform(get("/api/v1/books?size=4&page=2")).andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalPages").value(3)).andExpect(jsonPath("$.totalElements").value(9));
    }

    @Test
    void invalidSortOrOversizedPageIsRejectedAndInjectionStringsAreInert() throws Exception {
        mvc.perform(get("/api/v1/books?sort=title;drop")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/books?size=500")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/books?format=PDF")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/books").param("q", "' OR 1=1 --")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/v1/books").param("q", "%")).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void bookDetailMatchesWireframeThree() throws Exception {
        mvc.perform(get("/api/v1/books/7")).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Joy of Minimalism"))
                .andExpect(jsonPath("$.price").value(149.0))
                .andExpect(jsonPath("$.currency").value("INR"))
                .andExpect(jsonPath("$.publisher.name").value("ABC Publishers"))
                .andExpect(jsonPath("$.copiesSold").value(145))
                .andExpect(jsonPath("$.language").value("English"))
                .andExpect(jsonPath("$.format").value("PAPERBACK"))
                .andExpect(jsonPath("$.author.name").value("Daniel Reed"))
                .andExpect(jsonPath("$.author.photoUrl").value("/covers/author-daniel-reed.jpg"))
                .andExpect(jsonPath("$.backCoverUrl").value("/covers/joy-of-minimalism-back.jpg"))
                .andExpect(jsonPath("$.categories[0].name").value("Self-help"))
                .andExpect(jsonPath("$.tags[*].name", contains("Non-fiction", "Self Help")))
                .andExpect(jsonPath("$.reviewCount").value(1));
    }

    @Test
    void deliveryDateIsInTheFutureAndEbooksArriveSooner() throws Exception {
        LocalDate today = LocalDate.now();
        mvc.perform(get("/api/v1/books/7")).andExpect(jsonPath("$.deliveryBy").value(today.plusDays(5).toString()));
        mvc.perform(get("/api/v1/books/8")).andExpect(jsonPath("$.deliveryBy").value(today.plusDays(1).toString()));
    }

    @Test
    void relatedReadsExcludeTheBookAndPreferSharedCategoryOrTags() throws Exception {
        mvc.perform(get("/api/v1/books/7/related")).andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].id", not(hasItem(7))))
                .andExpect(jsonPath("$[*].title", containsInAnyOrder("The Art of Focus", "The Art of Learning",
                        "The Path to Success")));
        mvc.perform(get("/api/v1/books/999/related")).andExpect(status().isNotFound());
    }

    @Test
    void unknownBookOrAuthorIs404() throws Exception {
        mvc.perform(get("/api/v1/books/999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(get("/api/v1/authors/999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/books/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void reviewsEnforceLengthAndStarRange() throws Exception {
        postAs(demoToken, "/books/1/reviews", "{\"text\":\"Great\",\"stars\":4}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.reviewerName").value("Asha Rao")).andExpect(jsonPath("$.stars").value(4));
        mvc.perform(get("/api/v1/books/1/reviews")).andExpect(jsonPath("$[*].text", hasItem("Great")));
        postAs(demoToken, "/books/1/reviews", "{\"text\":\"" + "x".repeat(100) + "\",\"stars\":5}")
                .andExpect(status().isCreated());
        postAs(demoToken, "/books/1/reviews", "{\"text\":\"" + "x".repeat(101) + "\",\"stars\":5}")
                .andExpect(status().isBadRequest());
        postAs(demoToken, "/books/1/reviews", "{\"text\":\"ok\",\"stars\":0}").andExpect(status().isBadRequest());
        postAs(demoToken, "/books/1/reviews", "{\"text\":\"ok\",\"stars\":6}").andExpect(status().isBadRequest());
        postAs(demoToken, "/books/1/reviews", "{\"text\":\"   \",\"stars\":3}").andExpect(status().isBadRequest());
        postAs(demoToken, "/books/999/reviews", "{\"text\":\"ok\",\"stars\":3}").andExpect(status().isNotFound());
    }

    @Test
    void authorPageListsTheirBooks() throws Exception {
        mvc.perform(get("/api/v1/authors/7")).andExpect(jsonPath("$.name").value("Daniel Reed"))
                .andExpect(jsonPath("$.books", hasSize(1)));
    }
}
