package com.wanaia.domain.marketplace.dto;

import java.math.BigDecimal;
import java.util.List;

public record ListingQualityBreakdownDto(
    BigDecimal overallScore,
    String qualityTier, // HIGH, MEDIUM, BASIC
    int mediaScore, // max 25
    int specScore, // max 25
    int catalogMatchScore, // max 20
    int descriptionScore, // max 15
    int trustScore, // max 15
    List<String> improvementSuggestions
) {}
