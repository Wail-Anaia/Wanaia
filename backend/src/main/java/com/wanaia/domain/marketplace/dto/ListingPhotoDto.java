package com.wanaia.domain.marketplace.dto;

public record ListingPhotoDto(
    Long id,
    String photoUrl,
    String thumbnailUrl,
    String caption,
    Integer displayOrder,
    boolean isPrimary,
    boolean isVerified
) {}
