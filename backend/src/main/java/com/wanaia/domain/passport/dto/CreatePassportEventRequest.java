package com.wanaia.domain.passport.dto;

import com.wanaia.domain.passport.model.EventSourceType;
import com.wanaia.domain.passport.model.EventVisibility;
import com.wanaia.domain.passport.model.PassportEventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreatePassportEventRequest(
    @NotNull PassportEventType eventType,
    @NotNull LocalDate eventDate,
    Integer mileageKm,
    @NotNull EventSourceType sourceType,
    @NotNull EventVisibility visibility,
    @NotBlank String title,
    String description,
    String actorName,
    String evidenceReference
) {}
