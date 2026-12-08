package com.wanaia.security;

import com.wanaia.domain.user.model.UserRole;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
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
public class Phase4SecurityNegativeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private com.wanaia.domain.user.security.JwtTokenProvider jwtTokenProvider;

    private static final String PASSPORT_PUBLIC_ID_1 = "a1000000-0000-0000-0000-000000000001";

    private String getAuthHeader(Long userId, UUID publicId, String email, UserRole role) {
        com.wanaia.domain.user.security.UserPrincipal principal = new com.wanaia.domain.user.security.UserPrincipal(
            userId,
            publicId,
            email,
            "password",
            role,
            true,
            List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))
        );
        return "Bearer " + jwtTokenProvider.generateAccessToken(principal);
    }

    @Test
    @DisplayName("Negative Security: Anonymous user receives 401 Unauthorized on protected Garage & Profile routes")
    void anonymousReceives401OnProtectedRoutes() throws Exception {
        mockMvc.perform(get("/api/v1/garage/vehicles")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/profiles/me")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/consent")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"scope\":\"FULL_HISTORY\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Negative Security: User 2 receives 403 Forbidden accessing or modifying User 1's garage vehicle")
    void userCannotAccessOrMutateOtherUserGarageVehicle() throws Exception {
        String user2AuthHeader = getAuthHeader(2L, UUID.fromString("00000000-0000-0000-0000-000000000002"), "buyer.user@wanaia.com", UserRole.USER);

        mockMvc.perform(get("/api/v1/garage/vehicles/1/tco-analysis")
                .header("Authorization", user2AuthHeader)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/garage/vehicles/1")
                .header("Authorization", user2AuthHeader)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/garage/vehicles/1/expenses")
                .header("Authorization", user2AuthHeader)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/garage/vehicles/1")
                .header("Authorization", user2AuthHeader)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Negative Security: User 2 cannot log expenses for User 1's garage vehicle")
    void userCannotLogExpenseForOtherUserVehicle() throws Exception {
        String user2AuthHeader = getAuthHeader(2L, UUID.fromString("00000000-0000-0000-0000-000000000002"), "buyer.user@wanaia.com", UserRole.USER);

        String expenseJson = """
            {
                "expenseType": "MAINTENANCE",
                "amount": 1200.00,
                "currencyCode": "MAD",
                "expenseDate": "2026-04-01",
                "odometerKm": 35000,
                "expenseSource": "USER_ENTERED"
            }
        """;

        mockMvc.perform(post("/api/v1/garage/vehicles/1/expenses")
                .header("Authorization", user2AuthHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(expenseJson))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Negative Security: User 2 cannot grant or revoke passport consent for User 1's vehicle")
    void userCannotGrantConsentForOtherUserPassport() throws Exception {
        String user2AuthHeader = getAuthHeader(2L, UUID.fromString("00000000-0000-0000-0000-000000000002"), "buyer.user@wanaia.com", UserRole.USER);

        String grantJson = """
            {
                "scope": "FULL_HISTORY",
                "validForDays": 7
            }
        """;

        mockMvc.perform(post("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/consent")
                .header("Authorization", user2AuthHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(grantJson))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Negative Security: Non-owners, ordinary owners, and dealers cannot spoof authoritative passport events")
    void unauthorizedEventCreationAndSourceSpoofingRejected() throws Exception {
        String user1AuthHeader = getAuthHeader(1L, UUID.fromString("00000000-0000-0000-0000-000000000001"), "demo.seller@wanaia.com", UserRole.USER);
        String user2AuthHeader = getAuthHeader(2L, UUID.fromString("00000000-0000-0000-0000-000000000002"), "buyer.user@wanaia.com", UserRole.USER);
        String dealerAuthHeader = getAuthHeader(2L, UUID.fromString("00000000-0000-0000-0000-000000000002"), "dealer@wanaia.com", UserRole.DEALER);

        // Non-owner User 2 cannot add even an OWNER_DECLARED event to Passport 1
        String ownerEvent = """
            {
                "eventType": "SERVICE",
                "eventDate": "2026-04-01",
                "mileageKm": 49000,
                "sourceType": "OWNER_DECLARED",
                "visibility": "PUBLIC",
                "title": "Unauthorized service"
            }
        """;
        mockMvc.perform(post("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/events")
                .header("Authorization", user2AuthHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(ownerEvent))
            .andExpect(status().isForbidden());

        // Active owner User 1 cannot spoof DEALER_SERVICE or GOVERNMENT_REGISTRY
        String spoofDealerEvent = """
            {
                "eventType": "SERVICE",
                "eventDate": "2026-04-01",
                "mileageKm": 49000,
                "sourceType": "DEALER_SERVICE",
                "visibility": "PUBLIC",
                "title": "Fake verified dealer service"
            }
        """;
        mockMvc.perform(post("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/events")
                .header("Authorization", user1AuthHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(spoofDealerEvent))
            .andExpect(status().isForbidden());

        // Dealer cannot impersonate GOVERNMENT_REGISTRY
        String spoofRegistryEvent = """
            {
                "eventType": "INSPECTION",
                "eventDate": "2026-04-01",
                "mileageKm": 49000,
                "sourceType": "GOVERNMENT_REGISTRY",
                "visibility": "PUBLIC",
                "title": "Fake government registry"
            }
        """;
        mockMvc.perform(post("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/events")
                .header("Authorization", dealerAuthHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(spoofRegistryEvent))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Negative Security: Invalid consent token is rejected with 403 Forbidden")
    void invalidConsentTokenRejectedForPassportHistory() throws Exception {
        mockMvc.perform(get("/api/v1/passports/" + PASSPORT_PUBLIC_ID_1 + "/history")
                .header("X-Consent-Token", "fake-unauthorized-invalid-token")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("HTTP Error Handling: Invalid enum/JSON returns 400 and unknown route returns 404 without stack trace leaks")
    void malformedJsonAndUnknownRouteReturnCleanErrors() throws Exception {
        String user1AuthHeader = getAuthHeader(1L, UUID.fromString("00000000-0000-0000-0000-000000000001"), "demo.seller@wanaia.com", UserRole.USER);

        mockMvc.perform(post("/api/v1/garage/vehicles")
                .header("Authorization", user1AuthHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":2,\"registrationYear\":2022,\"currentMileageKm\":1000,\"ownershipStatus\":\"INVALID_ENUM\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success", is(false)))
            .andExpect(jsonPath("$.error.code", is("BAD_REQUEST")))
            .andExpect(jsonPath("$.error.message", not(containsString("com.wanaia"))));

        mockMvc.perform(get("/api/v1/garage/nonexistent-endpoint")
                .header("Authorization", user1AuthHeader)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.success", is(false)))
            .andExpect(jsonPath("$.error.code", is("ENDPOINT_NOT_FOUND")));
    }
}
