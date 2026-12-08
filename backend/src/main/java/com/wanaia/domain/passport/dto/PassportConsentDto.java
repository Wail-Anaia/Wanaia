package com.wanaia.domain.passport.dto;

import com.wanaia.domain.passport.model.ConsentScope;
import com.wanaia.domain.passport.model.ConsentStatus;
import java.time.Instant;

public record PassportConsentDto(
    Long id,
    String consentToken,
    String granteeEmail,
    ConsentScope scope,
    String purpose,
    ConsentStatus status,
    Instant grantedAt,
    Instant expiresAt,
    Instant revokedAt
) {}
