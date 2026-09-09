package com.wanaia.domain.comparison.controller;

import com.wanaia.common.api.ApiResponse;
import com.wanaia.domain.comparison.dto.ComparisonRequest;
import com.wanaia.domain.comparison.dto.ProductComparisonResponse;
import com.wanaia.domain.comparison.port.inbound.ComparisonPort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/compare")
@Tag(name = "Mobility Product Comparison", description = "Endpoints for comparing 2-4 mobility products and calculating dimension deltas")
public class ComparisonController {

    private final ComparisonPort comparisonPort;

    public ComparisonController(ComparisonPort comparisonPort) {
        this.comparisonPort = comparisonPort;
    }

    @PostMapping
    @Operation(summary = "Compare mobility products (POST)", description = "Side-by-side comparison of 2-4 vehicles with intelligent metric deltas and verdict")
    public ResponseEntity<ApiResponse<ProductComparisonResponse>> compareProducts(
        @RequestBody ComparisonRequest request
    ) {
        ProductComparisonResponse response = comparisonPort.compareProducts(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Compare mobility products (GET)", description = "Compare products by comma-separated product IDs")
    public ResponseEntity<ApiResponse<ProductComparisonResponse>> compareProductsGet(
        @RequestParam List<Long> ids,
        @RequestParam(defaultValue = "MA") String market
    ) {
        ComparisonRequest request = new ComparisonRequest(ids, market, null);
        ProductComparisonResponse response = comparisonPort.compareProducts(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
