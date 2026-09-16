package com.wanaia.domain.marketplace.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ListingProvenanceDto(
    String fieldName,
    String source,
    String verificationStatus,
    BigDecimal confidenceScore,
    String evidenceNotes,
    Instant recordedAt
) {}
