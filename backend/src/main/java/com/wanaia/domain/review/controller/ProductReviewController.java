package com.wanaia.domain.review.controller;

import com.wanaia.common.api.ApiResponse;
import com.wanaia.domain.review.dto.CreateReviewRequest;
import com.wanaia.domain.review.dto.OwnerInsightsReportDto;
import com.wanaia.domain.review.dto.ProductReviewDto;
import com.wanaia.domain.review.port.inbound.ProductReviewPort;
import com.wanaia.domain.user.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reviews")
@Tag(name = "Product Reviews & Owner Insights", description = "Endpoints for community reviews, owner verification, and deterministic consensus insights")
public class ProductReviewController {

    private final ProductReviewPort reviewPort;

    public ProductReviewController(ProductReviewPort reviewPort) {
        this.reviewPort = reviewPort;
    }

    @GetMapping("/product/{productId}")
    @Operation(summary = "Get list of published product reviews by vehicle product ID")
    public ResponseEntity<ApiResponse<List<ProductReviewDto>>> getProductReviews(@PathVariable Long productId) {
        List<ProductReviewDto> reviews = reviewPort.getProductReviews(productId);
        return ResponseEntity.ok(ApiResponse.success(reviews));
    }

    @GetMapping("/product/{productId}/insights")
    @Operation(summary = "Get aggregated deterministic Owner Insights report (OWNER_INSIGHTS_V1)")
    public ResponseEntity<ApiResponse<OwnerInsightsReportDto>> getProductInsights(@PathVariable Long productId) {
        OwnerInsightsReportDto insights = reviewPort.getProductInsights(productId);
        return ResponseEntity.ok(ApiResponse.success(insights));
    }

    @PostMapping
    @Operation(summary = "Submit a product review (Automatically checked for Verified Owner status)")
    public ResponseEntity<ApiResponse<ProductReviewDto>> submitReview(
        @Valid @RequestBody CreateReviewRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        ProductReviewDto created = reviewPort.submitReview(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(created));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove a product review (Author or Admin only)")
    public ResponseEntity<ApiResponse<Void>> deleteReview(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        boolean isAdmin = principal != null && principal.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        reviewPort.deleteReview(id, userId, isAdmin);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
