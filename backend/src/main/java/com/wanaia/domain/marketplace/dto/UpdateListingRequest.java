package com.wanaia.domain.marketplace.dto;

import com.wanaia.domain.marketplace.model.VehicleCondition;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import java.util.List;

public record UpdateListingRequest(
    String title,
    VehicleCondition condition,
    @DecimalMin(value = "1.0", message = "Asking price must be positive")
    BigDecimal askingPrice,
    Integer mileageKm,
    Integer registrationYear,
    Integer registrationMonth,
    String exteriorColor,
    String interiorColor,
    String city,
    String region,
    String description,
    List<String> photoUrls
) {}
