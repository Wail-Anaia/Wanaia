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

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
public class ProductReviewControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private com.wanaia.domain.user.security.JwtTokenProvider jwtTokenProvider;

    private String getAuthHeader(Long userId, UUID publicId, String email) {
        com.wanaia.domain.user.security.UserPrincipal principal = new com.wanaia.domain.user.security.UserPrincipal(
            userId,
            publicId,
            email,
            "password",
            com.wanaia.domain.user.model.UserRole.USER,
            true,
            List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"))
        );
        return "Bearer " + jwtTokenProvider.generateAccessToken(principal);
    }

    @Test
    @DisplayName("Reviews: Get product reviews and owner insights report")
    void shouldGetProductReviewsAndOwnerInsights() throws Exception {
        // 1. Get reviews for Product 1 (RAV4)
        mockMvc.perform(get("/api/v1/reviews/product/1")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data", not(empty())))
            .andExpect(jsonPath("$.data[0].verificationStatus", is("VERIFIED_OWNER")))
            .andExpect(jsonPath("$.data[0].overallRating", notNullValue()));

        // 2. Get Owner Insights for Product 1
        mockMvc.perform(get("/api/v1/reviews/product/1/insights")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.algorithmVersion", is("OWNER_INSIGHTS_V1")))
            .andExpect(jsonPath("$.data.sampleSize", greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.data.consensusOverallRating", notNullValue()))
            .andExpect(jsonPath("$.data.verifiedOwnerRatio", notNullValue()));
    }

    @Test
    @DisplayName("Reviews: Submit verified owner review via Garage linkage")
    void shouldSubmitReviewWithAutoOwnerVerification() throws Exception {
        String authHeader = getAuthHeader(1L, UUID.fromString("00000000-0000-0000-0000-000000000001"), "demo.seller@wanaia.com");

        String reviewJson = """
            {
                "productId": 1,
                "overallRating": 9.0,
                "reliabilityRating": 9.5,
                "comfortRating": 8.5,
                "performanceRating": 9.0,
                "realWorldConsumptionRating": 9.0,
                "reportedConsumptionMetric": 5.2,
                "title": "Un SUV hybride exceptionnel au quotidien",
                "headline": "Très satisfait de mon achat",
                "reviewText": "Véhicule extrêmement fiable, économique et confortable pour un usage familial quotidien.",
                "pros": "Consommation très basse en ville, silence de fonctionnement",
                "cons": "Système multimédia un peu daté",
                "ownershipDurationMonths": 24,
                "mileageDrivenKm": 35000,
                "isRecommended": true
            }
        """;

        mockMvc.perform(post("/api/v1/reviews")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(reviewJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.verificationStatus", is("VERIFIED_OWNER")))
            .andExpect(jsonPath("$.data.title", is("Un SUV hybride exceptionnel au quotidien")));

        // User 1 does not own product 7 in garage -> must receive COMMUNITY_MEMBER, not VERIFIED_OWNER
        String unownedReviewJson = """
            {
                "productId": 7,
                "overallRating": 7.5,
                "title": "Essai routier agréable",
                "reviewText": "Bonne citadine lors d'un essai en concession, mais je n'en suis pas propriétaire.",
                "isRecommended": true
            }
        """;

        mockMvc.perform(post("/api/v1/reviews")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(unownedReviewJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.verificationStatus", is("COMMUNITY_MEMBER")));
    }
}
