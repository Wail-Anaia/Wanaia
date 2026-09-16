package com.wanaia.domain.marketplace.dto;

import java.util.List;

public record MarketplaceSearchResponse(
    List<MarketplaceListingSummaryDto> items,
    MarketplaceFacetDistribution facets,
    int page,
    int size,
    long totalElements,
    int totalPages,
    boolean isLast,
    long executionTimeMs,
    String algorithmVersion
) {}
