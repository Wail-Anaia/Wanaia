package com.wanaia.domain.comparison.dto;

import com.wanaia.domain.profile.model.MobilityProfile;

import java.util.List;

public record ComparisonRequest(
    List<Long> productIds,
    String marketCode,
    MobilityProfile userProfile
) {}
