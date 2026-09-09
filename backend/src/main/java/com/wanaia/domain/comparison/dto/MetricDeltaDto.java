package com.wanaia.domain.comparison.dto;

import java.util.Map;

public record MetricDeltaDto(
    String metricKey,
    String metricLabel,
    String unit,
    Map<Long, String> valuesByProductId,
    Long winnerProductId,
    String winnerAdvantageDescription,
    boolean lowerIsBetter
) {}
