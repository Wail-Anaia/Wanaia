package com.wanaia.domain.marketplace.controller;

import com.wanaia.common.api.ApiResponse;
import com.wanaia.domain.marketplace.dto.MarketplaceFacetDistribution;
import com.wanaia.domain.marketplace.dto.MarketplaceSearchCriteria;
import com.wanaia.domain.marketplace.dto.MarketplaceSearchResponse;
import com.wanaia.domain.marketplace.model.SellerType;
import com.wanaia.domain.marketplace.model.VehicleCondition;
import com.wanaia.domain.marketplace.port.inbound.MarketplaceListingQueryPort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/marketplace/search")
@Tag(name = "Marketplace Search", description = "Endpoints for searching and filtering marketplace listings with dynamic facets and ranking")
public class MarketplaceSearchController {

    private final MarketplaceListingQueryPort queryPort;

    public MarketplaceSearchController(MarketplaceListingQueryPort queryPort) {
        this.queryPort = queryPort;
    }

    @GetMapping
    @Operation(summary = "Search marketplace listings with structured filters and marketplace ranking")
    public ResponseEntity<ApiResponse<MarketplaceSearchResponse>> search(
        @RequestParam(required = false) String query,
        @RequestParam(required = false) String category,
        @RequestParam(required = false, defaultValue = "MAR") String market,
        @RequestParam(required = false) List<String> brands,
        @RequestParam(required = false) List<String> models,
        @RequestParam(required = false) List<VehicleCondition> conditions,
        @RequestParam(required = false) List<SellerType> sellerTypes,
        @RequestParam(required = false) List<String> cities,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(required = false) Integer minMileage,
        @RequestParam(required = false) Integer maxMileage,
        @RequestParam(required = false) Integer minYear,
        @RequestParam(required = false) Integer maxYear,
        @RequestParam(required = false) Boolean certifiedOnly,
        @RequestParam(required = false) String dealRating,
        @RequestParam(required = false, defaultValue = "RELEVANCE") String sortBy,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        MarketplaceSearchCriteria criteria = new MarketplaceSearchCriteria(
            query, category, market, brands, models, conditions, sellerTypes, cities,
            minPrice, maxPrice, minMileage, maxMileage, minYear, maxYear,
            certifiedOnly, dealRating, sortBy, page, size
        );

        MarketplaceSearchResponse response = queryPort.searchListings(criteria);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/facets")
    @Operation(summary = "Compute marketplace facet counts based on current filters")
    public ResponseEntity<ApiResponse<MarketplaceFacetDistribution>> getFacets(
        @RequestParam(required = false) String query,
        @RequestParam(required = false) String category,
        @RequestParam(required = false, defaultValue = "MAR") String market,
        @RequestParam(required = false) List<String> cities,
        @RequestParam(required = false) List<VehicleCondition> conditions,
        @RequestParam(required = false) List<SellerType> sellerTypes,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice
    ) {
        MarketplaceSearchCriteria criteria = new MarketplaceSearchCriteria(
            query, category, market, null, null, conditions, sellerTypes, cities,
            minPrice, maxPrice, null, null, null, null, null, null, "RELEVANCE", 0, 0
        );

        MarketplaceFacetDistribution facets = queryPort.getFacets(criteria);
        return ResponseEntity.ok(ApiResponse.success(facets));
    }
}
