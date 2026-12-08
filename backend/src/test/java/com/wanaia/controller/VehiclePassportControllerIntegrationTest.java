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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
public class VehiclePassportControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private com.wanaia.domain.user.security.JwtTokenProvider jwtTokenProvider;

    private static final String PASSPORT_PUBLIC_ID_1 = "a1000000-0000-0000-0000-000000000001";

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
    @DisplayName("Passport Public Summary: Returns masked VIN, publicId, and trust tier")
    void shouldReturnPublicPassportSummary() throws Exception {
        mockMvc.perform(get("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.publicId", is(PASSPORT_PUBLIC_ID_1)))
            .andExpect(jsonPath("$.data.vinMasked", containsString("***")))
            .andExpect(jsonPath("$.data.trustTier", is("GOLD")))
            .andExpect(jsonPath("$.data.productId", is(1)));
    }

    @Test
    @DisplayName("Passport Trust Report: Calculates deterministic PASSPORT_TRUST_V1 score and continuity")
    void shouldReturnPassportTrustReport() throws Exception {
        mockMvc.perform(get("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/trust")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.algorithmVersion", is("PASSPORT_TRUST_V1")))
            .andExpect(jsonPath("$.data.trustScore", notNullValue()))
            .andExpect(jsonPath("$.data.anomalyDetected", is(false)))
            .andExpect(jsonPath("$.data.eventCoverageScore", notNullValue()))
            .andExpect(jsonPath("$.data.mileageContinuityScore", notNullValue()))
            .andExpect(jsonPath("$.data.verificationRatioScore", notNullValue()))
            .andExpect(jsonPath("$.data.tier", is("GOLD")));
    }

    @Test
    @DisplayName("Passport History: Scoped consent grants buyer access to CONSENT_REQUIRED docs/events without OWNER_ONLY")
    void shouldReturnPassportHistoryWithConsent() throws Exception {
        String authHeader = getAuthHeader(1L, UUID.fromString("00000000-0000-0000-0000-000000000001"), "demo.seller@wanaia.com");

        // 1. Grant consent using canonical endpoint & GrantConsentRequest
        String grantJson = """
            {
                "granteeEmail": "buyer@wanaia.com",
                "scope": "FULL_HISTORY",
                "purpose": "Pre-purchase inspection",
                "validForDays": 7
            }
        """;

        String grantResponse = mockMvc.perform(post("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/consent")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(grantJson))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        String consentToken = mapper.readTree(grantResponse).get("data").get("consentToken").asText();

        // 2. Access history via canonical X-Consent-Token header
        mockMvc.perform(get("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/history")
                .header("X-Consent-Token", consentToken)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.summary.publicId", is(PASSPORT_PUBLIC_ID_1)))
            .andExpect(jsonPath("$.data.accessScopeGranted", is("FULL_HISTORY")))
            .andExpect(jsonPath("$.data.events", not(empty())))
            .andExpect(jsonPath("$.data.documents", not(empty())));

        // 3. Without token, public caller only gets PUBLIC_ONLY scope and zero CONSENT_REQUIRED documents
        mockMvc.perform(get("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/history")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessScopeGranted", is("PUBLIC_ONLY")))
            .andExpect(jsonPath("$.data.documents", empty()));
    }

    @Test
    @DisplayName("Passport Lifecycle: Owner logs OWNER_DECLARED event, grants consent, revokes consent, and revoked token is rejected")
    void shouldGrantAndRevokeConsentAndRejectRevokedToken() throws Exception {
        String authHeader = getAuthHeader(1L, UUID.fromString("00000000-0000-0000-0000-000000000001"), "demo.seller@wanaia.com");

        // Owner records OWNER_DECLARED event -> forced to UNVERIFIED
        String eventJson = """
            {
                "eventType": "SERVICE",
                "eventDate": "2026-04-01",
                "mileageKm": 49500,
                "sourceType": "OWNER_DECLARED",
                "visibility": "OWNER_ONLY",
                "title": "Wiper blade replacement",
                "description": "Replaced front wiper blades",
                "actorName": "Owner"
            }
        """;

        mockMvc.perform(post("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/events")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(eventJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.verificationStatus", is("UNVERIFIED")))
            .andExpect(jsonPath("$.data.visibility", is("OWNER_ONLY")));

        // Grant consent
        String grantJson = """
            {
                "scope": "FULL_HISTORY",
                "validForDays": 2
            }
        """;

        String responseContent = mockMvc.perform(post("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/consent")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(grantJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.scope", is("FULL_HISTORY")))
            .andExpect(jsonPath("$.data.status", is("ACTIVE")))
            .andReturn().getResponse().getContentAsString();

        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        String consentToken = mapper.readTree(responseContent).get("data").get("consentToken").asText();

        // Owner's OWNER_ONLY event must NEVER be exposed through buyer's FULL_HISTORY consent token
        mockMvc.perform(get("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/history")
                .header("X-Consent-Token", consentToken)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.events[*].visibility", not(hasItem("OWNER_ONLY"))))
            .andExpect(jsonPath("$.data.events[*].visibility", not(hasItem("SYSTEM_ONLY"))));

        // Revoke consent
        mockMvc.perform(delete("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/consent/" + consentToken)
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)));

        // Revoked consent token must be rejected with 403 Forbidden (not downgraded to PUBLIC_ONLY)
        mockMvc.perform(get("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/history")
                .header("X-Consent-Token", consentToken)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isForbidden());
    }
}
