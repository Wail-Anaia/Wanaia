package com.wanaia.domain.search.dto;

public record FacetBucket(
    String key,
    String label,
    long count
) {}
