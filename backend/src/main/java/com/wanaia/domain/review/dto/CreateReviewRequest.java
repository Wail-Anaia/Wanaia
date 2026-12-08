package com.wanaia.domain.review.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CreateReviewRequest(
    @NotNull Long productId,
    Long garageVehicleId,
    @NotBlank String title,
    String headline,
    @NotBlank String reviewText,
    String pros,
    String cons,
    @NotNull @DecimalMin("1.0") @DecimalMax("10.0") BigDecimal overallRating,
    @DecimalMin("1.0") @DecimalMax("10.0") BigDecimal reliabilityRating,
    @DecimalMin("1.0") @DecimalMax("10.0") BigDecimal comfortRating,
    @DecimalMin("1.0") @DecimalMax("10.0") BigDecimal performanceRating,
    @DecimalMin("1.0") @DecimalMax("10.0") BigDecimal realWorldConsumptionRating,
    BigDecimal reportedConsumptionMetric,
    Integer ownershipDurationMonths,
    Integer mileageDrivenKm,
    Boolean isRecommended
) {}
