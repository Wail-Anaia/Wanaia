package com.wanaia.domain.marketplace.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MarketplaceListingSummaryDto(
    Long id,
    UUID uuid,
    String title,
    String slug,
    String categoryCode,
    String brandName,
    String modelName,
    String variantName,
    String condition,
    BigDecimal askingPrice,
    String currencyCode,
    Integer mileageKm,
    Integer registrationYear,
    String city,
    String region,
    String primaryPhotoUrl,
    String sellerType,
    String dealerName,
    boolean isCertified,
    BigDecimal listingQualityScore,
    BigDecimal dealScore,
    String dealRating,
    Instant publishedAt
) {}
