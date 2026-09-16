package com.wanaia.domain.marketplace.controller;

import com.wanaia.common.api.ApiResponse;
import com.wanaia.domain.marketplace.dto.*;
import com.wanaia.domain.marketplace.model.ListingStatus;
import com.wanaia.domain.marketplace.port.inbound.MarketplaceListingCommandPort;
import com.wanaia.domain.marketplace.port.inbound.MarketplaceListingQueryPort;
import com.wanaia.domain.user.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/marketplace/listings")
@Tag(name = "Marketplace Listings", description = "Endpoints for creating, managing, and retrieving marketplace listings")
public class MarketplaceListingController {

    private final MarketplaceListingCommandPort commandPort;
    private final MarketplaceListingQueryPort queryPort;

    public MarketplaceListingController(MarketplaceListingCommandPort commandPort, MarketplaceListingQueryPort queryPort) {
        this.commandPort = commandPort;
        this.queryPort = queryPort;
    }

    @PostMapping
    @Operation(summary = "Create a new marketplace listing (Draft)")
    public ResponseEntity<ApiResponse<MarketplaceListingDetailDto>> createListing(
        @Valid @RequestBody CreateListingRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : 1L; // Fallback for tests/unauthenticated mock
        MarketplaceListingDetailDto created = commandPort.createListing(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(created));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get marketplace listing detail by ID")
    public ResponseEntity<ApiResponse<MarketplaceListingDetailDto>> getListingById(@PathVariable Long id) {
        return queryPort.getListingDetailById(id)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "Get marketplace listing detail by Slug")
    public ResponseEntity<ApiResponse<MarketplaceListingDetailDto>> getListingBySlug(@PathVariable String slug) {
        return queryPort.getListingDetailBySlug(slug)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update marketplace listing details")
    public ResponseEntity<ApiResponse<MarketplaceListingDetailDto>> updateListing(
        @PathVariable Long id,
        @Valid @RequestBody UpdateListingRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : 1L;
        boolean isAdmin = principal != null && "ROLE_ADMIN".equals(principal.getAuthorities().iterator().next().getAuthority());
        MarketplaceListingDetailDto updated = commandPort.updateListing(id, request, userId, isAdmin);
        return ResponseEntity.ok(ApiResponse.success(updated));
    }

    @PatchMapping("/{id}/price")
    @Operation(summary = "Update listing asking price with immutable price history tracking")
    public ResponseEntity<ApiResponse<MarketplaceListingDetailDto>> updatePrice(
        @PathVariable Long id,
        @Valid @RequestBody UpdatePriceRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : 1L;
        boolean isAdmin = principal != null && "ROLE_ADMIN".equals(principal.getAuthorities().iterator().next().getAuthority());
        MarketplaceListingDetailDto updated = commandPort.updatePrice(id, request, userId, isAdmin);
        return ResponseEntity.ok(ApiResponse.success(updated));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update listing lifecycle status (PUBLISHED, PAUSED, SOLD, etc.)")
    public ResponseEntity<ApiResponse<MarketplaceListingDetailDto>> updateStatus(
        @PathVariable Long id,
        @RequestParam ListingStatus status,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : 1L;
        boolean isAdmin = principal != null && "ROLE_ADMIN".equals(principal.getAuthorities().iterator().next().getAuthority());
        MarketplaceListingDetailDto updated = commandPort.updateStatus(id, status, userId, isAdmin);
        return ResponseEntity.ok(ApiResponse.success(updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove a marketplace listing")
    public ResponseEntity<ApiResponse<Void>> deleteListing(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : 1L;
        boolean isAdmin = principal != null && "ROLE_ADMIN".equals(principal.getAuthorities().iterator().next().getAuthority());
        commandPort.deleteListing(id, userId, isAdmin);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/my")
    @Operation(summary = "Get current authenticated seller's listings")
    public ResponseEntity<ApiResponse<MarketplaceSearchResponse>> getMyListings(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : 1L;
        MarketplaceSearchResponse res = queryPort.getSellerListings(userId, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success(res));
    }

    @GetMapping("/dealer/{dealerId}")
    @Operation(summary = "Get all listings published by a specific dealer")
    public ResponseEntity<ApiResponse<MarketplaceSearchResponse>> getDealerListings(
        @PathVariable Long dealerId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        MarketplaceSearchResponse res = queryPort.getDealerListings(dealerId, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success(res));
    }
}
