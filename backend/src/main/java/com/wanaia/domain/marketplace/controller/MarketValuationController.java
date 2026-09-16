package com.wanaia.domain.marketplace.controller;

import com.wanaia.common.api.ApiResponse;
import com.wanaia.domain.marketplace.dto.MarketValuationReportDto;
import com.wanaia.domain.marketplace.dto.MarketValuationRequest;
import com.wanaia.domain.marketplace.port.inbound.MarketValuationPort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/marketplace/valuation")
@Tag(name = "Market Valuation & Deal Score", description = "Endpoints for computing fair market valuations and observed Deal Scores")
public class MarketValuationController {

    private final MarketValuationPort valuationPort;

    public MarketValuationController(MarketValuationPort valuationPort) {
        this.valuationPort = valuationPort;
    }

    @PostMapping
    @Operation(summary = "Calculate versioned market valuation and estimated deal attractiveness")
    public ResponseEntity<ApiResponse<MarketValuationReportDto>> calculateValuation(@Valid @RequestBody MarketValuationRequest request) {
        MarketValuationReportDto report = valuationPort.calculateValuation(request);
        return ResponseEntity.ok(ApiResponse.success(report));
    }

    @GetMapping("/listing/{listingId}")
    @Operation(summary = "Get valuation and deal score report for a specific marketplace listing")
    public ResponseEntity<ApiResponse<MarketValuationReportDto>> getListingValuation(@PathVariable Long listingId) {
        MarketValuationReportDto report = valuationPort.getListingValuation(listingId);
        return ResponseEntity.ok(ApiResponse.success(report));
    }
}
