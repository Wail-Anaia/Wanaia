package com.wanaia.domain.search.dto;

import java.util.List;

public record SearchExecutionMetadata(
    String rankingAlgorithmVersion,
    long executionTimeMs,
    String marketCode,
    String detectedLanguage,
    List<String> activeFiltersApplied
) {}
