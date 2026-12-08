package com.wanaia.domain.review.dto;

import com.wanaia.domain.review.model.ReviewStatus;
import com.wanaia.domain.review.model.ReviewVerificationStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record ProductReviewDto(
    Long id,
    Long productId,
    Long userId,
    ReviewVerificationStatus verificationStatus,
    ReviewStatus status,
    String title,
    String headline,
    String reviewText,
    String pros,
    String cons,
    BigDecimal overallRating,
    BigDecimal reliabilityRating,
    BigDecimal comfortRating,
    BigDecimal performanceRating,
    BigDecimal realWorldConsumptionRating,
    BigDecimal reportedConsumptionMetric,
    Integer ownershipDurationMonths,
    Integer mileageDrivenKm,
    Integer helpfulVotes,
    boolean isRecommended,
    Instant createdAt
) {}
