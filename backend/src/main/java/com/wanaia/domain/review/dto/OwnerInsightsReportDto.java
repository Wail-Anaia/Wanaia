package com.wanaia.domain.review.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OwnerInsightsReportDto(
    String algorithmVersion,
    Long productId,
    int sampleSize,
    int verifiedOwnerCount,
    BigDecimal verifiedOwnerRatio,
    BigDecimal consensusOverallRating,
    BigDecimal consensusReliability,
    BigDecimal consensusComfort,
    BigDecimal consensusPerformance,
    BigDecimal consensusConsumptionRating,
    BigDecimal averageReportedConsumption,
    BigDecimal recommendationRatePct,
    BigDecimal confidenceLevel,
    String dataSufficiency, // SUFFICIENT (N >= 5), PARTIAL (N >= 1), INSUFFICIENT_DATA (N = 0)
    List<String> keyStrengths,
    List<String> keyWeaknesses,
    Instant generatedAt
) {}
