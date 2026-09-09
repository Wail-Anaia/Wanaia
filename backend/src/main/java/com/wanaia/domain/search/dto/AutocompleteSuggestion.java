package com.wanaia.domain.search.dto;

public record AutocompleteSuggestion(
    String text,
    String type, // BRAND, MODEL, PRODUCT, CATEGORY
    String slug,
    String subtitle,
    Double score,
    String categoryCode,
    String canonicalUrl
) {}
