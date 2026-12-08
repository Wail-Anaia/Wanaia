package com.wanaia.domain.passport.dto;

import com.wanaia.domain.passport.model.PassportVerificationTier;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PassportTrustReportDto(
    String algorithmVersion,
    Long passportId,
    BigDecimal trustScore,
    BigDecimal confidenceLevel,
    PassportVerificationTier tier,
    boolean anomalyDetected,
    BigDecimal eventCoverageScore,
    BigDecimal mileageContinuityScore,
    BigDecimal verificationRatioScore,
    List<String> explanations,
    Instant calculatedAt
) {}
