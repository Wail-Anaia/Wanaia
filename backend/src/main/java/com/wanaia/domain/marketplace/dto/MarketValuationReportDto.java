package com.wanaia.domain.marketplace.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public record MarketValuationReportDto(
    String algorithmVersion,
    Long productId,
    String variantName,
    Integer registrationYear,
    Integer mileageKm,
    BigDecimal estimatedFairValue,
    BigDecimal valueLowRange,
    BigDecimal valueHighRange,
    String currencyCode,
    String dataSufficiency, // SUFFICIENT, INSUFFICIENT_DATA
    int observedSampleCount,
    BigDecimal observedMedianPrice,
    BigDecimal observedP25Price,
    BigDecimal observedP75Price,
    BigDecimal mileageAdjustment,
    BigDecimal conditionAdjustment,
    String confidenceLevel, // HIGH, MEDIUM, LOW, INSUFFICIENT_DATA
    String dataClassification, // SYNTHETIC_DEMO, OBSERVED_VERIFIED
    BigDecimal computedDealScore,
    String computedDealRating,
    Instant calculatedAt,
    Map<String, Object> valuationAssumptions
) {}
