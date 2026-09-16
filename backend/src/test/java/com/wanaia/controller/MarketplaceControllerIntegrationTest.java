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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
public class MarketplaceControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private com.wanaia.domain.user.security.JwtTokenProvider jwtTokenProvider;

    private String getAuthHeader() {
        com.wanaia.domain.user.security.UserPrincipal principal = new com.wanaia.domain.user.security.UserPrincipal(
            1L,
            java.util.UUID.fromString("00000000-0000-0000-0000-000000000001"),
            "demo.seller@wanaia.com",
            "password",
            com.wanaia.domain.user.model.UserRole.USER,
            true,
            java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"))
        );
        return "Bearer " + jwtTokenProvider.generateAccessToken(principal);
    }

    @Test
    @DisplayName("Marketplace Search: Search published listings with filters, pagination, and ranking")
    void shouldSearchPublishedListings() throws Exception {
        mockMvc.perform(get("/api/v1/marketplace/search")
                .param("market", "MAR")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.items", not(empty())))
            .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(3)))
            .andExpect(jsonPath("$.data.algorithmVersion", is("MARKETPLACE_RANKING_V1")))
            .andExpect(jsonPath("$.data.items[0].askingPrice", notNullValue()))
            .andExpect(jsonPath("$.data.items[0].listingQualityScore", notNullValue()));
    }

    @Test
    @DisplayName("Marketplace Facets: Returns dynamic counts by condition, city, and seller type")
    void shouldReturnMarketplaceFacets() throws Exception {
        mockMvc.perform(get("/api/v1/marketplace/search/facets")
                .param("market", "MAR")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.cities", not(empty())))
            .andExpect(jsonPath("$.data.conditions", not(empty())))
            .andExpect(jsonPath("$.data.sellerTypes", not(empty())));
    }

    @Test
    @DisplayName("Marketplace Listing Detail: Returns complete listing with canonical product, photo metadata, price history, provenance, and valuation")
    void shouldReturnCompleteListingDetail() throws Exception {
        mockMvc.perform(get("/api/v1/marketplace/listings/1")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.id", is(1)))
            .andExpect(jsonPath("$.data.title", containsString("RAV4")))
            .andExpect(jsonPath("$.data.askingPrice", is(330000.0)))
            .andExpect(jsonPath("$.data.currencyCode", is("MAD")))
            .andExpect(jsonPath("$.data.photos", not(empty())))
            .andExpect(jsonPath("$.data.priceHistory", not(empty())))
            .andExpect(jsonPath("$.data.provenanceRecords", not(empty())))
            .andExpect(jsonPath("$.data.qualityBreakdown.qualityTier", is("HIGH")))
            .andExpect(jsonPath("$.data.valuationReport", notNullValue()))
            .andExpect(jsonPath("$.data.seller.displayName", notNullValue()))
            .andExpect(jsonPath("$.data.canonicalProduct.variantName", notNullValue()));
    }

    @Test
    @DisplayName("Market Valuation: Calculates fair market value, depreciation, mileage adjustment, and Deal Score")
    void shouldCalculateValuationReport() throws Exception {
        String requestJson = """
            {
                "productId": 1,
                "registrationYear": 2022,
                "mileageKm": 45000,
                "condition": "USED",
                "marketCode": "MAR",
                "askingPrice": 330000.00
            }
        """;

        mockMvc.perform(post("/api/v1/marketplace/valuation")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.algorithmVersion", is("VALUATION_V1")))
            .andExpect(jsonPath("$.data.estimatedFairValue", notNullValue()))
            .andExpect(jsonPath("$.data.mileageAdjustment", notNullValue()))
            .andExpect(jsonPath("$.data.computedDealRating", notNullValue()));
    }

    @Test
    @DisplayName("Listing Lifecycle: Create, Update Price, and Update Status")
    void shouldHandleListingLifecycleAndPriceHistory() throws Exception {
        String authHeader = getAuthHeader();

        // 1. Create Draft Listing
        String createJson = """
            {
                "title": "2023 Peugeot 208 GT Line 1.2 PureTech",
                "productId": 7,
                "categoryId": 1,
                "marketId": 1,
                "sellerType": "PRIVATE_SELLER",
                "condition": "USED",
                "askingPrice": 210000.00,
                "currencyCode": "MAD",
                "mileageKm": 22000,
                "registrationYear": 2023,
                "registrationMonth": 4,
                "exteriorColor": "Yellow Faro",
                "city": "Casablanca",
                "region": "Casablanca-Settat",
                "description": "Peugeot 208 en parfait état, révision effectuée.",
                "photoUrls": ["https://assets.wanaia.com/listings/208_test.jpg"]
            }
        """;

        String responseContent = mockMvc.perform(post("/api/v1/marketplace/listings")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.status", is("DRAFT")))
            .andExpect(jsonPath("$.data.askingPrice", is(210000.0)))
            .andReturn().getResponse().getContentAsString();

        // Extract ID
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        Long listingId = mapper.readTree(responseContent).get("data").get("id").asLong();

        // 2. Update Price with Reduction
        String priceJson = """
            {
                "newPrice": 199000.00,
                "reason": "PRICE_REDUCTION"
            }
        """;

        mockMvc.perform(patch("/api/v1/marketplace/listings/" + listingId + "/price")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(priceJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.askingPrice", is(199000.0)))
            .andExpect(jsonPath("$.data.priceHistory", hasSize(2)));

        // 3. Publish Listing
        mockMvc.perform(patch("/api/v1/marketplace/listings/" + listingId + "/status")
                .header("Authorization", authHeader)
                .param("status", "PUBLISHED")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.status", is("PUBLISHED")))
            .andExpect(jsonPath("$.data.publishedAt", notNullValue()));
    }
}
