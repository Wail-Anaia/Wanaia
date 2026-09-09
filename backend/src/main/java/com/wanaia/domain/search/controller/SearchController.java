package com.wanaia.domain.search.controller;

import com.wanaia.common.api.ApiResponse;
import com.wanaia.domain.search.dto.*;
import com.wanaia.domain.search.port.inbound.SearchExecutionPort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/search")
@Tag(name = "Search & Discovery Intelligence", description = "Endpoints for mobility catalog search, autocomplete, and facet aggregations")
public class SearchController {

    private final SearchExecutionPort searchPort;

    public SearchController(SearchExecutionPort searchPort) {
        this.searchPort = searchPort;
    }

    @GetMapping
    @Operation(summary = "Search mobility products", description = "Full-text and faceted search across all mobility categories")
    public ResponseEntity<ApiResponse<SearchResultPage>> search(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) List<String> brand,
        @RequestParam(required = false) List<String> bodyStyle,
        @RequestParam(required = false) List<String> propulsion,
        @RequestParam(required = false) List<String> transmission,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(required = false) Integer minYear,
        @RequestParam(required = false) Integer maxYear,
        @RequestParam(required = false) Integer minSeats,
        @RequestParam(required = false) Integer minBoot,
        @RequestParam(required = false) Integer minPower,
        @RequestParam(required = false) Double minRange,
        @RequestParam(required = false) Double maxConsumption,
        @RequestParam(defaultValue = "MA") String market,
        @RequestParam(defaultValue = "en") String locale,
        @RequestParam(defaultValue = "RELEVANCE") String sortBy,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        SearchCriteria criteria = new SearchCriteria(
            q,
            category,
            brand,
            bodyStyle,
            propulsion,
            transmission,
            minPrice,
            maxPrice,
            minYear,
            maxYear,
            minSeats,
            minBoot,
            minPower,
            minRange,
            maxConsumption,
            market,
            locale,
            sortBy,
            page,
            size
        );

        SearchResultPage result = searchPort.search(criteria);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/autocomplete")
    @Operation(summary = "Autocomplete suggestions", description = "Typo-tolerant autocomplete for brands, models, and vehicles")
    public ResponseEntity<ApiResponse<List<AutocompleteSuggestion>>> autocomplete(
        @RequestParam String q,
        @RequestParam(defaultValue = "MA") String market,
        @RequestParam(defaultValue = "8") int limit
    ) {
        List<AutocompleteSuggestion> suggestions = searchPort.autocomplete(q, market, limit);
        return ResponseEntity.ok(ApiResponse.success(suggestions));
    }

    @GetMapping("/facets")
    @Operation(summary = "Search facet distribution", description = "Aggregates available counts across category, brand, and propulsion dimensions")
    public ResponseEntity<ApiResponse<SearchFacetDistribution>> getFacets(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(defaultValue = "MA") String market
    ) {
        SearchCriteria criteria = new SearchCriteria(
            q, category, null, null, null, null, null, null, null, null, null, null, null, null, null, market, "en", "RELEVANCE", 0, 0
        );
        SearchFacetDistribution facets = searchPort.getFacets(criteria);
        return ResponseEntity.ok(ApiResponse.success(facets));
    }
}
