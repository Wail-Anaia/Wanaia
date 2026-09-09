package com.wanaia.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wanaia.domain.comparison.dto.ComparisonRequest;
import com.wanaia.domain.profile.model.MobilityProfile;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
public class ComparisonControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Comparison: Comparing 2 products returns side-by-side specs, scores, and deltas")
    void shouldCompareTwoProducts() throws Exception {
        ComparisonRequest request = new ComparisonRequest(List.of(1L, 2L), "MAR", null);

        mockMvc.perform(post("/api/v1/compare")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.products", hasSize(2)))
            .andExpect(jsonPath("$.data.dimensionComparisons", not(empty())))
            .andExpect(jsonPath("$.data.overallVerdictSummary", notNullValue()));
    }

    @Test
    @DisplayName("Comparison: GET endpoint with comma-separated IDs compares products")
    void shouldCompareProductsViaGet() throws Exception {
        mockMvc.perform(get("/api/v1/compare")
                .param("ids", "1,2")
                .param("market", "MAR")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.products", hasSize(2)));
    }

    @Test
    @DisplayName("Comparison: Including Mobility Profile calculates personal fit score in comparison")
    void shouldCompareProductsWithPersonalProfile() throws Exception {
        MobilityProfile profile = new MobilityProfile(1L, "MA", "MAD", BigDecimal.valueOf(450000.00));
        profile.setTypicalPassengerCount(5);
        profile.setPriorityFuelEconomy(5);

        ComparisonRequest request = new ComparisonRequest(List.of(1L, 2L), "MAR", profile);

        mockMvc.perform(post("/api/v1/compare")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.products[0].personalFitScore", notNullValue()));
    }
}
