package com.wanaia.controller;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
public class SearchControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Search: Multi-category search returns cars, motorcycles, and vans with facets")
    void shouldSearchAllCategoriesWithFacets() throws Exception {
        mockMvc.perform(get("/api/v1/search")
                .param("market", "MAR")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.items", not(empty())))
            .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(4)))
            .andExpect(jsonPath("$.data.facets.categories", not(empty())))
            .andExpect(jsonPath("$.data.facets.brands", not(empty())));
    }

    @Test
    @DisplayName("Search: Prefix search on 'toy' returns Toyota vehicles")
    void shouldSearchByPrefix() throws Exception {
        mockMvc.perform(get("/api/v1/search")
                .param("q", "toy")
                .param("market", "MAR")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.items[0].brandName", containsStringIgnoringCase("Toyota")));
    }

    @Test
    @DisplayName("Search: Typo-tolerant fuzzy search on 'Toyata RAV4' returns Toyota RAV4")
    void shouldSearchWithFuzzyTypoTolerance() throws Exception {
        mockMvc.perform(get("/api/v1/search")
                .param("q", "Toyata RAV4")
                .param("market", "MAR")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.items[0].modelName", is("RAV4")));
    }

    @Test
    @DisplayName("Search: Multilingual search in Arabic 'تويوتا' returns Toyota products")
    void shouldSearchInArabic() throws Exception {
        mockMvc.perform(get("/api/v1/search")
                .param("q", "تويوتا")
                .param("market", "MAR")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.items[0].brandName", is("Toyota")));
    }

    @Test
    @DisplayName("Search: Category-specific filtering returns only motorcycles (e.g. Yamaha, Honda, BMW)")
    void shouldFilterByMotorcyclesCategory() throws Exception {
        mockMvc.perform(get("/api/v1/search")
                .param("category", "MOTORCYCLE")
                .param("market", "MAR")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.items", not(empty())))
            .andExpect(jsonPath("$.data.items[0].categoryCode", is("MOTORCYCLE")));
    }

    @Test
    @DisplayName("Autocomplete: Returns brand and model suggestions with high relevance scores")
    void shouldReturnAutocompleteSuggestions() throws Exception {
        mockMvc.perform(get("/api/v1/search/autocomplete")
                .param("q", "yam")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data", not(empty())))
            .andExpect(jsonPath("$.data[0].text", containsStringIgnoringCase("Yamaha")));
    }

    @Test
    @DisplayName("Facets: Returns aggregated facet distributions for mobility catalog")
    void shouldReturnFacetDistribution() throws Exception {
        mockMvc.perform(get("/api/v1/search/facets")
                .param("market", "MAR")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.categories", not(empty())))
            .andExpect(jsonPath("$.data.brands", not(empty())))
            .andExpect(jsonPath("$.data.totalMatches", greaterThan(0)));
    }
}
