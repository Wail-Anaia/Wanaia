package com.wanaia.domain.passport.dto;

import com.wanaia.domain.passport.model.PassportVerificationTier;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PassportPublicSummaryDto(
    UUID publicId,
    String vinMasked,
    Long productId,
    Long marketId,
    Integer modelYear,
    Integer currentMileageKm,
    BigDecimal passportTrustScore,
    BigDecimal trustConfidenceLevel,
    PassportVerificationTier trustTier,
    boolean hasMileageRollbackAnomaly,
    int verifiedEventCount,
    Instant lastRecordedAt
) {}
