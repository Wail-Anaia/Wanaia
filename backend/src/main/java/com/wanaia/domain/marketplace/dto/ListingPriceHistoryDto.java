package com.wanaia.domain.marketplace.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ListingPriceHistoryDto(
    Long id,
    BigDecimal price,
    String currencyCode,
    String changeReason,
    Instant recordedAt
) {}
