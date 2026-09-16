package com.wanaia.domain.marketplace.dto;

import com.wanaia.domain.marketplace.model.VehicleCondition;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record MarketValuationRequest(
    @NotNull(message = "Product ID is required")
    Long productId,

    @NotNull(message = "Registration year is required")
    Integer registrationYear,

    @NotNull(message = "Mileage is required")
    @Positive(message = "Mileage must be positive")
    Integer mileageKm,

    VehicleCondition condition,

    String marketCode,

    BigDecimal askingPrice // Optional asking price to compute Deal Score against valuation
) {}
