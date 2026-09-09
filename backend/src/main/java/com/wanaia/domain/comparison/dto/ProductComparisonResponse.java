package com.wanaia.domain.comparison.dto;

import java.util.List;

public record ProductComparisonResponse(
    String algorithmVersion,
    String marketCode,
    List<ComparedProductDto> products,
    List<DimensionComparisonDto> dimensionComparisons,
    String overallVerdictSummary
) {}
