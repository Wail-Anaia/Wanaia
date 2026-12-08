package com.wanaia.domain.passport.dto;

import com.wanaia.domain.passport.model.EventSourceType;
import com.wanaia.domain.passport.model.EventVerificationStatus;
import com.wanaia.domain.passport.model.EventVisibility;
import com.wanaia.domain.passport.model.PassportEventType;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PassportEventDto(
    Long id,
    PassportEventType eventType,
    LocalDate eventDate,
    Integer mileageKm,
    EventSourceType sourceType,
    EventVerificationStatus verificationStatus,
    EventVisibility visibility,
    String title,
    String description,
    String actorName,
    String evidenceReference,
    BigDecimal confidenceScore,
    boolean isAnomaly,
    String anomalyDetails
) {}
