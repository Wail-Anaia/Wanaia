package com.wanaia.domain.comparison.dto;

import com.wanaia.domain.decision.model.GlobalScoreOutput;
import com.wanaia.domain.decision.model.PersonalFitScoreOutput;
import com.wanaia.domain.decision.model.TcoOutput;

import java.math.BigDecimal;
import java.util.List;

public record ComparedProductDto(
    Long productId,
    String brandName,
    String modelName,
    String variantName,
    String categoryCode,
    String bodyStyle,
    Integer releaseYear,
    BigDecimal basePrice,
    String currencyCode,
    String propulsionType,
    String transmissionType,
    Integer powerHp,
    Integer torqueNm,
    Double acceleration0100s,
    Double fuelConsumptionMetric,
    Double electricRangeKm,
    Integer seatCount,
    Integer bootCapacityLiters,
    Double safetyRatingNcap,
    GlobalScoreOutput globalScore,
    PersonalFitScoreOutput personalFitScore,
    TcoOutput.TcoHorizonBreakdown fiveYearTco,
    List<String> keyStrengths,
    List<String> keyTradeOffs
) {}
