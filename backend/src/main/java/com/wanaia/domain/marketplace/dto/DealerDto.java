package com.wanaia.domain.marketplace.dto;

import java.math.BigDecimal;

public record DealerDto(
    Long id,
    String name,
    String slug,
    String city,
    String address,
    String phonePublic,
    String emailPublic,
    String websiteUrl,
    String logoUrl,
    String verificationLevel,
    BigDecimal rating,
    Integer reviewCount
) {}
