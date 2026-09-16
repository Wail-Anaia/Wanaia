package com.wanaia.domain.marketplace.dto;

import com.wanaia.domain.marketplace.model.SellerType;
import com.wanaia.domain.marketplace.model.VehicleCondition;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;

public record CreateListingRequest(
    @NotBlank(message = "Title is required")
    String title,

    @NotNull(message = "Product ID reference is required")
    Long productId,

    @NotNull(message = "Category ID reference is required")
    Long categoryId,

    @NotNull(message = "Market ID is required")
    Long marketId,

    @NotNull(message = "Seller type is required")
    SellerType sellerType,

    Long dealerId,

    Long passportId,

    @NotNull(message = "Vehicle condition is required")
    VehicleCondition condition,

    @NotNull(message = "Asking price is required")
    @DecimalMin(value = "1.0", message = "Asking price must be positive")
    BigDecimal askingPrice,

    String currencyCode,

    @Positive(message = "Mileage must be positive")
    Integer mileageKm,

    Integer registrationYear,

    Integer registrationMonth,

    String exteriorColor,

    String interiorColor,

    String vin,

    @NotBlank(message = "City is required")
    String city,

    String region,

    String countryCode,

    String description,

    List<String> photoUrls
) {}
