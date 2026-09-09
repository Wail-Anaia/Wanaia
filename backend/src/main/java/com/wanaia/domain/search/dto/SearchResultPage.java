package com.wanaia.domain.search.dto;

import java.util.List;

public record SearchResultPage(
    List<SearchResultItemDto> items,
    int page,
    int size,
    long totalElements,
    int totalPages,
    SearchFacetDistribution facets,
    SearchExecutionMetadata metadata
) {}
