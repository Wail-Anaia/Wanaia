package com.wanaia.domain.search.dto;

import java.math.BigDecimal;
import java.util.List;

public record SearchFacetDistribution(
    List<FacetBucket> categories,
    List<FacetBucket> brands,
    List<FacetBucket> bodyStyles,
    List<FacetBucket> propulsionTypes,
    List<FacetBucket> transmissionTypes,
    BigDecimal minPriceObserved,
    BigDecimal maxPriceObserved,
    long totalMatches
) {}
