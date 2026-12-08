package com.wanaia.domain.passport.service;

import com.wanaia.common.exception.ResourceNotFoundException;
import com.wanaia.domain.garage.port.inbound.GaragePort;
import com.wanaia.domain.passport.dto.*;
import com.wanaia.domain.passport.engine.PassportTrustCalculatorV1;
import com.wanaia.domain.passport.model.*;
import com.wanaia.domain.passport.port.inbound.VehiclePassportPort;
import com.wanaia.domain.passport.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class VehiclePassportService implements VehiclePassportPort {

    private final VehiclePassportRepository passportRepository;
    private final PassportEventRepository eventRepository;
    private final PassportDocumentRepository documentRepository;
    private final PassportAccessConsentRepository consentRepository;
    private final PassportTrustCalculatorV1 trustCalculator;
    private final GaragePort garagePort;

    public VehiclePassportService(
        VehiclePassportRepository passportRepository,
        PassportEventRepository eventRepository,
        PassportDocumentRepository documentRepository,
        PassportAccessConsentRepository consentRepository,
        PassportTrustCalculatorV1 trustCalculator,
        GaragePort garagePort
    ) {
        this.passportRepository = passportRepository;
        this.eventRepository = eventRepository;
        this.documentRepository = documentRepository;
        this.consentRepository = consentRepository;
        this.trustCalculator = trustCalculator;
        this.garagePort = garagePort;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PassportPublicSummaryDto> getPublicSummary(UUID publicId) {
        return passportRepository.findByPublicId(publicId)
            .map(this::toPublicSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PassportFullHistoryDto> getFullHistory(UUID publicId, Long requesterUserId, String consentToken) {
        VehiclePassport passport = passportRepository.findByPublicId(publicId)
            .orElse(null);
        if (passport == null) return Optional.empty();

        List<PassportEvent> allEvents = eventRepository.findByPassportIdOrderByEventDateDesc(passport.getId());
        List<PassportDocument> allDocs = documentRepository.findByPassportId(passport.getId());

        // Compute deterministic trust report without mutating managed entities on read
        PassportTrustReportDto trustReport = trustCalculator.calculateTrust(
            snapshotForReadOnlyTrust(passport),
            snapshotEvents(allEvents),
            allDocs
        );

        boolean hasConsentToken = consentToken != null && !consentToken.isBlank();
        ConsentScope grantedScope = null;

        if (hasConsentToken) {
            PassportAccessConsent consent = consentRepository.findByConsentToken(consentToken)
                .orElseThrow(() -> new AccessDeniedException("Passport consent token is invalid."));

            if (!consent.getPassportId().equals(passport.getId())) {
                throw new AccessDeniedException("Passport consent token does not belong to this vehicle passport.");
            }
            if (!consent.isValid()) {
                throw new AccessDeniedException("Passport consent token has been revoked or expired.");
            }
            if (consent.getGranteeUserId() != null && !consent.getGranteeUserId().equals(requesterUserId)) {
                throw new AccessDeniedException("Passport consent token is restricted to another user.");
            }
            grantedScope = consent.getScope();
        }

        // When a consent token is explicitly used, enforce consent-only view (never leak OWNER_ONLY).
        // When no consent token is provided, an authenticated active owner receives owner-level history.
        boolean isOwnerView = !hasConsentToken
            && requesterUserId != null
            && garagePort.isActiveOwnerOfPassport(requesterUserId, passport.getId());

        final ConsentScope effectiveScope = grantedScope;
        final boolean effectiveOwnerView = isOwnerView;

        List<PassportEventDto> visibleEvents = allEvents.stream()
            .filter(e -> isEventVisible(e, effectiveScope, effectiveOwnerView))
            .map(this::toEventDto)
            .collect(Collectors.toList());

        List<PassportDocumentDto> visibleDocs = allDocs.stream()
            .filter(d -> isDocumentVisible(d, effectiveScope, effectiveOwnerView))
            .map(this::toDocDto)
            .collect(Collectors.toList());

        String effectiveAccessScope = effectiveOwnerView
            ? "OWNER_FULL"
            : (effectiveScope != null ? effectiveScope.name() : "PUBLIC_ONLY");

        PassportPublicSummaryDto summary = toPublicSummary(passport);
        return Optional.of(new PassportFullHistoryDto(
            summary,
            visibleEvents,
            visibleDocs,
            effectiveAccessScope,
            trustReport
        ));
    }

    @Override
    public PassportEventDto addEvent(UUID publicId, CreatePassportEventRequest request, Long actorUserId, Set<String> actorRoles) {
        VehiclePassport passport = passportRepository.findByPublicId(publicId)
            .orElseThrow(() -> new ResourceNotFoundException("VehiclePassport", "publicId", publicId));

        Set<String> safeRoles = (actorRoles != null) ? actorRoles : Set.of();
        boolean isAdmin = safeRoles.contains("ROLE_ADMIN") || safeRoles.contains("ROLE_SUPER_ADMIN");
        boolean isDealer = safeRoles.contains("ROLE_DEALER") || safeRoles.contains("ROLE_DEALER_ADMIN");
        boolean isActiveOwner = actorUserId != null && garagePort.isActiveOwnerOfPassport(actorUserId, passport.getId());

        if (!isAdmin && !isDealer && !isActiveOwner) {
            throw new AccessDeniedException("Only the active vehicle owner, an authorized partner, or an administrator may record passport events.");
        }

        if (!isAdmin) {
            if (request.visibility() == EventVisibility.SYSTEM_ONLY) {
                throw new AccessDeniedException("Only system administrators may create SYSTEM_ONLY events.");
            }
            if (request.eventType() == PassportEventType.ANOMALY_RECORD || request.eventType() == PassportEventType.REGISTRATION) {
                throw new AccessDeniedException("Official registration and anomaly events require administrator privileges.");
            }

            if (isDealer) {
                boolean validDealerSource = request.sourceType() == EventSourceType.DEALER_SERVICE
                    || (request.sourceType() == EventSourceType.OWNER_DECLARED && isActiveOwner);
                if (!validDealerSource) {
                    throw new AccessDeniedException("Dealers cannot impersonate government registries, inspection centers, or system sources.");
                }
                if (request.visibility() == EventVisibility.OWNER_ONLY && !isActiveOwner) {
                    throw new AccessDeniedException("Partners cannot create OWNER_ONLY events for vehicles they do not own.");
                }
            } else {
                // Ordinary active owner: strictly limited to OWNER_DECLARED (UNVERIFIED)
                if (request.sourceType() != EventSourceType.OWNER_DECLARED) {
                    throw new AccessDeniedException("Vehicle owners may only record OWNER_DECLARED events and cannot impersonate dealers, inspection centers, or registries.");
                }
            }
        }

        PassportEvent event = new PassportEvent();
        event.setPassportId(passport.getId());
        event.setEventType(request.eventType());
        event.setEventDate(request.eventDate());
        event.setMileageKm(request.mileageKm());
        event.setSourceType(request.sourceType());
        event.setVisibility(request.visibility());
        event.setTitle(request.title());
        event.setDescription(request.description());
        event.setActorName(request.actorName());
        event.setEvidenceReference(request.evidenceReference());

        // Strict provenance verification: ordinary users NEVER self-verify
        boolean verifiedByAuthorizedSource =
            (isAdmin && request.sourceType() != EventSourceType.OWNER_DECLARED)
                || (isDealer && request.sourceType() == EventSourceType.DEALER_SERVICE);

        event.setVerificationStatus(verifiedByAuthorizedSource ? EventVerificationStatus.VERIFIED : EventVerificationStatus.UNVERIFIED);

        // Append-only mileage rollback detection
        if (request.mileageKm() != null && request.mileageKm() > 0) {
            if (passport.getCurrentMileageKm() != null && request.mileageKm() < passport.getCurrentMileageKm()) {
                event.setAnomaly(true);
                event.setAnomalyDetails("Recorded mileage is lower than current verified vehicle mileage.");
                passport.setHasMileageRollbackAnomaly(true);
            } else {
                passport.setCurrentMileageKm(request.mileageKm());
                passport.setLastMileageRecordedAt(Instant.now());
            }
        }

        PassportEvent saved = eventRepository.save(event);

        // Recalculate trust
        List<PassportEvent> allEvents = eventRepository.findByPassportIdOrderByEventDateDesc(passport.getId());
        List<PassportDocument> allDocs = documentRepository.findByPassportId(passport.getId());
        trustCalculator.calculateTrust(passport, allEvents, allDocs);
        passportRepository.save(passport);

        return toEventDto(saved);
    }

    @Override
    public PassportConsentDto grantConsent(UUID publicId, GrantConsentRequest request, Long grantorUserId) {
        VehiclePassport passport = passportRepository.findByPublicId(publicId)
            .orElseThrow(() -> new ResourceNotFoundException("VehiclePassport", "publicId", publicId));

        if (grantorUserId == null || !garagePort.isActiveOwnerOfPassport(grantorUserId, passport.getId())) {
            throw new AccessDeniedException("Only an active owner of this vehicle may grant passport access consent.");
        }

        String token = generateSecureToken();
        int days = (request.validForDays() != null && request.validForDays() > 0) ? request.validForDays() : 30;

        PassportAccessConsent consent = new PassportAccessConsent();
        consent.setPassportId(passport.getId());
        consent.setGrantorUserId(grantorUserId);
        consent.setGranteeEmail(request.granteeEmail());
        consent.setConsentToken(token);
        consent.setScope(request.scope());
        consent.setPurpose(request.purpose());
        consent.setStatus(ConsentStatus.ACTIVE);
        consent.setGrantedAt(Instant.now());
        consent.setExpiresAt(Instant.now().plus(days, ChronoUnit.DAYS));

        PassportAccessConsent saved = consentRepository.save(consent);
        return toConsentDto(saved);
    }

    @Override
    public void revokeConsent(UUID publicId, String consentToken, Long grantorUserId) {
        if (grantorUserId == null) {
            throw new AccessDeniedException("Authenticated user required to revoke consent.");
        }

        VehiclePassport passport = passportRepository.findByPublicId(publicId)
            .orElseThrow(() -> new ResourceNotFoundException("VehiclePassport", "publicId", publicId));

        PassportAccessConsent consent = consentRepository.findByConsentToken(consentToken)
            .orElseThrow(() -> new ResourceNotFoundException("PassportAccessConsent", "consentToken", consentToken));

        if (!consent.getPassportId().equals(passport.getId()) || !consent.getGrantorUserId().equals(grantorUserId)) {
            throw new AccessDeniedException("Only the grantor user may revoke this consent.");
        }

        consent.setStatus(ConsentStatus.REVOKED);
        consent.setRevokedAt(Instant.now());
        consentRepository.save(consent);
    }

    @Override
    public PassportTrustReportDto evaluateTrust(UUID publicId) {
        VehiclePassport passport = passportRepository.findByPublicId(publicId)
            .orElseThrow(() -> new ResourceNotFoundException("VehiclePassport", "publicId", publicId));

        List<PassportEvent> allEvents = eventRepository.findByPassportIdOrderByEventDateDesc(passport.getId());
        List<PassportDocument> allDocs = documentRepository.findByPassportId(passport.getId());

        PassportTrustReportDto report = trustCalculator.calculateTrust(passport, allEvents, allDocs);
        passportRepository.save(passport);
        return report;
    }

    /**
     * Explicit service-layer privacy enforcement:
     * - SYSTEM_ONLY: never exposed through public or buyer-consent APIs.
     * - OWNER_ONLY: visible ONLY to authorized active owners; FULL_HISTORY consent never overrides this.
     * - PUBLIC: visible to everyone.
     * - CONSENT_REQUIRED: visible to active owners, or when a valid consent authorizes the requested scope.
     */
    public boolean isEventVisible(PassportEvent event, ConsentScope scope, boolean isActiveOwner) {
        if (event == null || event.getVisibility() == null) {
            return false;
        }
        return switch (event.getVisibility()) {
            case SYSTEM_ONLY -> false;
            case OWNER_ONLY -> isActiveOwner;
            case PUBLIC -> true;
            case CONSENT_REQUIRED -> isActiveOwner || matchesEventConsentScope(event, scope);
        };
    }

    private boolean matchesEventConsentScope(PassportEvent event, ConsentScope scope) {
        if (scope == null) {
            return false;
        }
        return switch (scope) {
            case FULL_HISTORY -> true;
            case MAINTENANCE_ONLY -> event.getEventType() == PassportEventType.SERVICE
                || event.getEventType() == PassportEventType.MILEAGE_RECORD;
            case TECHNICAL_INSPECTION_ONLY -> event.getEventType() == PassportEventType.INSPECTION
                || event.getEventType() == PassportEventType.REGISTRATION;
        };
    }

    public boolean isDocumentVisible(PassportDocument doc, ConsentScope scope, boolean isActiveOwner) {
        if (doc == null || doc.getPrivacyLevel() == null) {
            return false;
        }
        return switch (doc.getPrivacyLevel()) {
            case OWNER_ONLY -> isActiveOwner;
            case PUBLIC -> true;
            case CONSENT_REQUIRED -> isActiveOwner || matchesDocConsentScope(doc, scope);
        };
    }

    private boolean matchesDocConsentScope(PassportDocument doc, ConsentScope scope) {
        if (scope == null) {
            return false;
        }
        return switch (scope) {
            case FULL_HISTORY -> true;
            case MAINTENANCE_ONLY -> doc.getDocumentType() == DocumentType.INVOICE
                || doc.getDocumentType() == DocumentType.WARRANTY_RECORD;
            case TECHNICAL_INSPECTION_ONLY -> doc.getDocumentType() == DocumentType.TECHNICAL_CONTROL_CERTIFICATE
                || doc.getDocumentType() == DocumentType.REGISTRATION_CARD;
        };
    }

    private VehiclePassport snapshotForReadOnlyTrust(VehiclePassport p) {
        VehiclePassport copy = new VehiclePassport();
        copy.setId(p.getId());
        copy.setPublicId(p.getPublicId());
        copy.setVinHash(p.getVinHash());
        copy.setVinMasked(p.getVinMasked());
        copy.setProductId(p.getProductId());
        copy.setMarketId(p.getMarketId());
        copy.setModelYear(p.getModelYear());
        copy.setCurrentMileageKm(p.getCurrentMileageKm());
        copy.setHasMileageRollbackAnomaly(p.isHasMileageRollbackAnomaly());
        return copy;
    }

    private List<PassportEvent> snapshotEvents(List<PassportEvent> events) {
        return events.stream().map(e -> {
            PassportEvent copy = new PassportEvent();
            copy.setId(e.getId());
            copy.setPassportId(e.getPassportId());
            copy.setEventType(e.getEventType());
            copy.setEventDate(e.getEventDate());
            copy.setMileageKm(e.getMileageKm());
            copy.setSourceType(e.getSourceType());
            copy.setVerificationStatus(e.getVerificationStatus());
            copy.setVisibility(e.getVisibility());
            copy.setAnomaly(e.isAnomaly());
            return copy;
        }).toList();
    }

    private PassportPublicSummaryDto toPublicSummary(VehiclePassport p) {
        List<PassportEvent> events = eventRepository.findByPassportIdOrderByEventDateDesc(p.getId());
        int verifiedCount = (int) events.stream()
            .filter(e -> e.getVerificationStatus() == EventVerificationStatus.VERIFIED)
            .count();

        return new PassportPublicSummaryDto(
            p.getPublicId(),
            p.getVinMasked(),
            p.getProductId(),
            p.getMarketId(),
            p.getModelYear(),
            p.getCurrentMileageKm(),
            p.getPassportTrustScore(),
            p.getTrustConfidenceLevel(),
            p.getTrustTier(),
            p.isHasMileageRollbackAnomaly(),
            verifiedCount,
            p.getLastMileageRecordedAt()
        );
    }

    private PassportEventDto toEventDto(PassportEvent e) {
        return new PassportEventDto(
            e.getId(),
            e.getEventType(),
            e.getEventDate(),
            e.getMileageKm(),
            e.getSourceType(),
            e.getVerificationStatus(),
            e.getVisibility(),
            e.getTitle(),
            e.getDescription(),
            e.getActorName(),
            e.getEvidenceReference(),
            e.getConfidenceScore(),
            e.isAnomaly(),
            e.getAnomalyDetails()
        );
    }

    private PassportDocumentDto toDocDto(PassportDocument d) {
        return new PassportDocumentDto(
            d.getId(),
            d.getDocumentType(),
            d.getPrivacyLevel(),
            d.getTitle(),
            d.getMimeType(),
            d.getFileSizeBytes(),
            d.getSha256Hash(),
            d.isVerified()
        );
    }

    private PassportConsentDto toConsentDto(PassportAccessConsent c) {
        return new PassportConsentDto(
            c.getId(),
            c.getConsentToken(),
            c.getGranteeEmail(),
            c.getScope(),
            c.getPurpose(),
            c.getStatus(),
            c.getGrantedAt(),
            c.getExpiresAt(),
            c.getRevokedAt()
        );
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
