package com.wanaia.domain.marketplace.dto;

public record PublicSellerDto(
    Long id,
    String displayName,
    String sellerType,
    String city,
    boolean isVerified,
    String memberSinceYear
) {}
