package com.wanaia.domain.profile.controller;

import com.wanaia.common.api.ApiResponse;
import com.wanaia.domain.profile.dto.MobilityProfileDto;
import com.wanaia.domain.profile.port.inbound.MobilityProfilePort;
import com.wanaia.domain.user.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/profiles")
@Tag(name = "Mobility Profiles", description = "Endpoints for user mobility profile management and personal fit preferences")
public class MobilityProfileController {

    private final MobilityProfilePort profilePort;

    public MobilityProfileController(MobilityProfilePort profilePort) {
        this.profilePort = profilePort;
    }

    @GetMapping("/me")
    @Operation(summary = "Get the authenticated user's Mobility Profile")
    public ResponseEntity<ApiResponse<MobilityProfileDto>> getMyProfile(@AuthenticationPrincipal UserPrincipal principal) {
        Long userId = (principal != null) ? principal.getId() : null;
        return profilePort.getProfileByUserId(userId)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/me")
    @Operation(summary = "Create or update the authenticated user's Mobility Profile")
    public ResponseEntity<ApiResponse<MobilityProfileDto>> updateMyProfile(
        @Valid @RequestBody MobilityProfileDto request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        MobilityProfileDto updated = profilePort.saveOrUpdateProfile(userId, request);
        return ResponseEntity.ok(ApiResponse.success(updated));
    }
}
