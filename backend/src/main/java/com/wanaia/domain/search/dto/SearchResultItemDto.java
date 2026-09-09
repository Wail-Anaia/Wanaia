package com.wanaia.domain.search.dto;

import java.math.BigDecimal;

public record SearchResultItemDto(
    Long productId,
    String slug,
    String brandName,
    String brandSlug,
    String modelName,
    String modelSlug,
    String variantName,
    String categoryCode,
    String bodyStyle,
    Integer releaseYear,
    String propulsionType,
    String transmissionType,
    Integer combinedPowerHp,
    Double wltpConsumptionMetric,
    Double electricRangeWltpKm,
    Integer seatCount,
    Integer bootCapacityLiters,
    Double safetyRatingNcap,
    BigDecimal localPrice,
    String currencyCode,
    Double wanaiaScore,
    Double matchScore,
    String matchType // EXACT, PREFIX, FUZZY, FILTER_MATCH
) {}
