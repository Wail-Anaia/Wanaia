package com.wanaia.domain.passport.dto;

import com.wanaia.domain.passport.model.ConsentScope;
import jakarta.validation.constraints.NotNull;

public record GrantConsentRequest(
    String granteeEmail,
    @NotNull ConsentScope scope,
    String purpose,
    Integer validForDays
) {}
