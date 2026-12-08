package com.wanaia.domain.passport.port.inbound;

import com.wanaia.domain.passport.dto.*;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface VehiclePassportPort {
    Optional<PassportPublicSummaryDto> getPublicSummary(UUID publicId);
    Optional<PassportFullHistoryDto> getFullHistory(UUID publicId, Long requesterUserId, String consentToken);
    PassportEventDto addEvent(UUID publicId, CreatePassportEventRequest request, Long actorUserId, Set<String> actorRoles);
    PassportConsentDto grantConsent(UUID publicId, GrantConsentRequest request, Long grantorUserId);
    void revokeConsent(UUID publicId, String consentToken, Long grantorUserId);
    PassportTrustReportDto evaluateTrust(UUID publicId);
}
