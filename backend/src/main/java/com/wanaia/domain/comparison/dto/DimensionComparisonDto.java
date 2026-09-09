package com.wanaia.domain.comparison.dto;

import java.util.List;

public record DimensionComparisonDto(
    String dimensionKey,
    String dimensionTitle,
    List<MetricDeltaDto> metrics
) {}
