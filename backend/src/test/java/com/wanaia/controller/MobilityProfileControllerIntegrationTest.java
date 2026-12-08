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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
public class MobilityProfileControllerIntegrationTest {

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
    @DisplayName("Mobility Profile: Save and retrieve authenticated user mobility profile")
    void shouldGetAndUpdateMobilityProfile() throws Exception {
        String authHeader = getAuthHeader(1L, UUID.fromString("00000000-0000-0000-0000-000000000001"), "demo.seller@wanaia.com");

        // 1. Create / Update profile
        String updateJson = """
            {
                "annualMileageKm": 25000,
                "dailyMileageKm": 45,
                "typicalPassengerCount": 4,
                "hasHomeCharging": true,
                "hasWorkCharging": false,
                "budgetMax": 380000.00,
                "preferredCurrency": "MAD"
            }
        """;

        mockMvc.perform(put("/api/v1/profiles/me")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.annualMileageKm", is(25000)))
            .andExpect(jsonPath("$.data.typicalPassengerCount", is(4)))
            .andExpect(jsonPath("$.data.hasHomeCharging", is(true)))
            .andExpect(jsonPath("$.data.budgetMax", is(380000.0)));

        // 2. Retrieve profile via GET
        mockMvc.perform(get("/api/v1/profiles/me")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.userId", is(1)))
            .andExpect(jsonPath("$.data.annualMileageKm", is(25000)))
            .andExpect(jsonPath("$.data.typicalPassengerCount", is(4)));

        // 3. Verify Personal Fit Score integrates persisted MobilityProfile
        mockMvc.perform(get("/api/v1/decisions/personal-fit/1?userId=1")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.fitScoreValue", notNullValue()));
    }
}
