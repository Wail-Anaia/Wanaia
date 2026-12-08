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
public class GarageControllerIntegrationTest {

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
    @DisplayName("My Garage: List user vehicles with status, mileage, and passport linkage")
    void shouldListUserGarageVehicles() throws Exception {
        String authHeader = getAuthHeader(1L, UUID.fromString("00000000-0000-0000-0000-000000000001"), "demo.seller@wanaia.com");

        mockMvc.perform(get("/api/v1/garage/vehicles")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data", not(empty())))
            .andExpect(jsonPath("$.data[0].customNickname", notNullValue()))
            .andExpect(jsonPath("$.data[0].ownershipStatus", is("OWNED")))
            .andExpect(jsonPath("$.data[0].passportId", notNullValue()));
    }

    @Test
    @DisplayName("My Garage: Add vehicle, log expense, and compute TCO against DecisionEnginePort TCO_V1 baseline")
    void shouldManageGarageVehicleAndExpenses() throws Exception {
        String authHeader = getAuthHeader(1L, UUID.fromString("00000000-0000-0000-0000-000000000001"), "demo.seller@wanaia.com");

        // 1. Add Garage Vehicle
        String addVehicleJson = """
            {
                "productId": 2,
                "customNickname": "Daily Duster",
                "registrationYear": 2021,
                "currentMileageKm": 52000,
                "purchasePrice": 165000.00,
                "purchaseDate": "2021-06-15",
                "ownershipStatus": "OWNED"
            }
        """;

        String addResponse = mockMvc.perform(post("/api/v1/garage/vehicles")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(addVehicleJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.customNickname", is("Daily Duster")))
            .andExpect(jsonPath("$.data.currentMileageKm", is(52000)))
            .andReturn().getResponse().getContentAsString();

        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        Long garageVehicleId = mapper.readTree(addResponse).get("data").get("id").asLong();

        // 2. Log Expense
        String expenseJson = """
            {
                "expenseType": "FUEL",
                "amount": 650.00,
                "currencyCode": "MAD",
                "expenseDate": "2026-03-10",
                "odometerKm": 52500,
                "energyQuantity": 52.0,
                "notes": "Full tank Shell V-Power",
                "expenseSource": "USER_ENTERED"
            }
        """;

        mockMvc.perform(post("/api/v1/garage/vehicles/" + garageVehicleId + "/expenses")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(expenseJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.amount", is(650.0)))
            .andExpect(jsonPath("$.data.expenseType", is("FUEL")));

        // 3. Get Actual TCO Analysis on canonical endpoint /tco-analysis (backed by TCO_V1)
        mockMvc.perform(get("/api/v1/garage/vehicles/" + garageVehicleId + "/tco-analysis")
                .header("Authorization", authHeader)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.algorithmVersion", is("TCO_ACTUAL_V1")))
            .andExpect(jsonPath("$.data.theoreticalAlgorithmVersion", is("TCO_V1")))
            .andExpect(jsonPath("$.data.theoreticalSnapshotHash", notNullValue()))
            .andExpect(jsonPath("$.data.garageVehicleId", is(garageVehicleId.intValue())))
            .andExpect(jsonPath("$.data.totalActualExpenses", is(650.0)))
            .andExpect(jsonPath("$.data.theoreticalMonthlyTco", notNullValue()))
            .andExpect(jsonPath("$.data.assumptions.THEORETICAL_TCO", notNullValue()))
            .andExpect(jsonPath("$.data.assumptions.ACTUAL_TCO", notNullValue()))
            .andExpect(jsonPath("$.data.assumptions.TCO_DEVIATION", notNullValue()));
    }
}
