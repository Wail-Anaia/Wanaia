package com.wanaia.domain.passport.controller;

import com.wanaia.common.api.ApiResponse;
import com.wanaia.domain.passport.dto.*;
import com.wanaia.domain.passport.port.inbound.VehiclePassportPort;
import com.wanaia.domain.user.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/passports")
@Tag(name = "Vehicle Passports", description = "Endpoints for vehicle digital passport, verified timeline, consent sharing, and trust scoring")
public class VehiclePassportController {

    private final VehiclePassportPort passportPort;

    public VehiclePassportController(VehiclePassportPort passportPort) {
        this.passportPort = passportPort;
    }

    @GetMapping("/{publicId}")
    @Operation(summary = "Get public vehicle passport summary by public UUID (Non-identifying / Masked)")
    public ResponseEntity<ApiResponse<PassportPublicSummaryDto>> getPublicSummary(@PathVariable UUID publicId) {
        return passportPort.getPublicSummary(publicId)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{publicId}/history")
    @Operation(summary = "Get passport event timeline (Public events by default, or scoped history if valid consent token is provided)")
    public ResponseEntity<ApiResponse<PassportFullHistoryDto>> getFullHistory(
        @PathVariable UUID publicId,
        @RequestHeader(value = "X-Consent-Token", required = false) String consentTokenHeader,
        @RequestParam(value = "consentToken", required = false) String consentTokenQuery,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        String token = (consentTokenHeader != null && !consentTokenHeader.isBlank())
            ? consentTokenHeader
            : consentTokenQuery;

        Long requesterId = (principal != null) ? principal.getId() : null;

        return passportPort.getFullHistory(publicId, requesterId, token)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{publicId}/trust")
    @Operation(summary = "Get comprehensive passport trust score breakdown (PASSPORT_TRUST_V1)")
    public ResponseEntity<ApiResponse<PassportTrustReportDto>> getTrustReport(@PathVariable UUID publicId) {
        PassportTrustReportDto report = passportPort.evaluateTrust(publicId);
        return ResponseEntity.ok(ApiResponse.success(report));
    }

    @PostMapping("/{publicId}/events")
    @Operation(summary = "Record a new passport event (Registration, Service, Inspection, Mileage)")
    public ResponseEntity<ApiResponse<PassportEventDto>> addEvent(
        @PathVariable UUID publicId,
        @Valid @RequestBody CreatePassportEventRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        Set<String> actorRoles = (principal != null)
            ? principal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet())
            : Set.of();
        PassportEventDto created = passportPort.addEvent(publicId, request, userId, actorRoles);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(created));
    }

    @PostMapping("/{publicId}/consent")
    @Operation(summary = "Grant time-aware scoped access consent to a prospective buyer or third party")
    public ResponseEntity<ApiResponse<PassportConsentDto>> grantConsent(
        @PathVariable UUID publicId,
        @Valid @RequestBody GrantConsentRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        PassportConsentDto consent = passportPort.grantConsent(publicId, request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(consent));
    }

    @DeleteMapping("/{publicId}/consent/{consentToken}")
    @Operation(summary = "Revoke previously granted passport access consent")
    public ResponseEntity<ApiResponse<Void>> revokeConsent(
        @PathVariable UUID publicId,
        @PathVariable String consentToken,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        passportPort.revokeConsent(publicId, consentToken, userId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
