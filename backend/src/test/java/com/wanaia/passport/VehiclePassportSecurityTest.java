package com.wanaia.passport;

import com.wanaia.domain.garage.port.inbound.GaragePort;
import com.wanaia.domain.passport.dto.CreatePassportEventRequest;
import com.wanaia.domain.passport.dto.GrantConsentRequest;
import com.wanaia.domain.passport.dto.PassportEventDto;
import com.wanaia.domain.passport.dto.PassportFullHistoryDto;
import com.wanaia.domain.passport.engine.PassportTrustCalculatorV1;
import com.wanaia.domain.passport.model.*;
import com.wanaia.domain.passport.repository.*;
import com.wanaia.domain.passport.service.VehiclePassportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class VehiclePassportSecurityTest {

    private VehiclePassportService service;
    private VehiclePassport passport;
    private UUID passportUuid;

    private List<PassportEvent> stubEvents = List.of();
    private List<PassportDocument> stubDocs = List.of();
    private Map<String, PassportAccessConsent> stubConsents = new HashMap<>();
    private boolean ownerCheckResult = false;

    @BeforeEach
    void setUp() {
        passportUuid = UUID.fromString("a1000000-0000-0000-0000-000000000001");
        passport = new VehiclePassport("hash", "JTD***28", 1L, 1L, 2022);
        passport.setId(1L);
        passport.setPublicId(passportUuid);
        passport.setCurrentMileageKm(40000);

        stubEvents = List.of();
        stubDocs = List.of();
        stubConsents = new HashMap<>();
        ownerCheckResult = false;

        VehiclePassportRepository passportRepo = proxy(VehiclePassportRepository.class, (method, args) -> {
            if ("findByPublicId".equals(method.getName()) && passportUuid.equals(args[0])) {
                return Optional.of(passport);
            }
            if ("save".equals(method.getName())) {
                return args[0];
            }
            return Optional.empty();
        });

        PassportEventRepository eventRepo = proxy(PassportEventRepository.class, (method, args) -> {
            if ("findByPassportIdOrderByEventDateDesc".equals(method.getName())) {
                return stubEvents;
            }
            if ("save".equals(method.getName())) {
                return args[0];
            }
            return List.of();
        });

        PassportDocumentRepository docRepo = proxy(PassportDocumentRepository.class, (method, args) -> {
            if ("findByPassportId".equals(method.getName())) {
                return stubDocs;
            }
            return List.of();
        });

        PassportAccessConsentRepository consentRepo = proxy(PassportAccessConsentRepository.class, (method, args) -> {
            if ("findByConsentToken".equals(method.getName())) {
                return Optional.ofNullable(stubConsents.get((String) args[0]));
            }
            if ("save".equals(method.getName())) {
                return args[0];
            }
            return Optional.empty();
        });

        GaragePort garagePort = proxy(GaragePort.class, (method, args) -> {
            if ("isActiveOwnerOfPassport".equals(method.getName())) {
                return ownerCheckResult;
            }
            return Optional.empty();
        });

        service = new VehiclePassportService(
            passportRepo,
            eventRepo,
            docRepo,
            consentRepo,
            new PassportTrustCalculatorV1(),
            garagePort
        );
    }

    @Test
    @DisplayName("Non-owner cannot grant passport consent even when authenticated")
    void nonOwnerCannotGrantConsent() {
        ownerCheckResult = false;
        GrantConsentRequest req = new GrantConsentRequest("buyer@wanaia.com", ConsentScope.FULL_HISTORY, "Inspection", 7);

        assertThrows(AccessDeniedException.class, () -> service.grantConsent(passportUuid, req, 2L));
    }

    @Test
    @DisplayName("Ordinary owner cannot forge VERIFIED/DEALER/REGISTRY/ANOMALY events")
    void ordinaryOwnerCannotImpersonateAuthoritativeSources() {
        ownerCheckResult = true;

        CreatePassportEventRequest dealerSpoof = new CreatePassportEventRequest(
            PassportEventType.SERVICE, LocalDate.now(), 45000,
            EventSourceType.DEALER_SERVICE, EventVisibility.PUBLIC,
            "Spoofed Dealer Service", "desc", "Fake Dealer", "REF"
        );
        assertThrows(AccessDeniedException.class,
            () -> service.addEvent(passportUuid, dealerSpoof, 1L, Set.of("ROLE_USER")));

        CreatePassportEventRequest sysOnlySpoof = new CreatePassportEventRequest(
            PassportEventType.SERVICE, LocalDate.now(), 45000,
            EventSourceType.OWNER_DECLARED, EventVisibility.SYSTEM_ONLY,
            "Spoofed System Visibility", "desc", "Owner", "REF"
        );
        assertThrows(AccessDeniedException.class,
            () -> service.addEvent(passportUuid, sysOnlySpoof, 1L, Set.of("ROLE_USER")));
    }

    @Test
    @DisplayName("Ordinary owner can only add UNVERIFIED OWNER_DECLARED events")
    void ordinaryOwnerAddsUnverifiedOwnerDeclaredEvent() {
        ownerCheckResult = true;

        CreatePassportEventRequest validOwnerEvent = new CreatePassportEventRequest(
            PassportEventType.SERVICE, LocalDate.now(), 45000,
            EventSourceType.OWNER_DECLARED, EventVisibility.CONSENT_REQUIRED,
            "Oil change", "Replaced engine oil", "Owner", "REC-1"
        );

        PassportEventDto created = service.addEvent(passportUuid, validOwnerEvent, 1L, Set.of("ROLE_USER"));
        assertEquals(EventVerificationStatus.UNVERIFIED, created.verificationStatus());
        assertEquals(EventSourceType.OWNER_DECLARED, created.sourceType());
    }

    @Test
    @DisplayName("FULL_HISTORY consent exposes PUBLIC and CONSENT_REQUIRED but NEVER OWNER_ONLY or SYSTEM_ONLY")
    void privacyRulesStrictlyEnforcedInDomainLayer() {
        PassportEvent pub = makeEvent(1L, PassportEventType.REGISTRATION, EventVisibility.PUBLIC);
        PassportEvent consentService = makeEvent(2L, PassportEventType.SERVICE, EventVisibility.CONSENT_REQUIRED);
        PassportEvent consentInspect = makeEvent(3L, PassportEventType.INSPECTION, EventVisibility.CONSENT_REQUIRED);
        PassportEvent ownerOnly = makeEvent(4L, PassportEventType.MILEAGE_RECORD, EventVisibility.OWNER_ONLY);
        PassportEvent sysOnly = makeEvent(5L, PassportEventType.ANOMALY_RECORD, EventVisibility.SYSTEM_ONLY);

        stubEvents = List.of(pub, consentService, consentInspect, ownerOnly, sysOnly);

        PassportAccessConsent fullConsent = new PassportAccessConsent();
        fullConsent.setPassportId(1L);
        fullConsent.setScope(ConsentScope.FULL_HISTORY);
        fullConsent.setStatus(ConsentStatus.ACTIVE);
        fullConsent.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));
        stubConsents.put("valid-full-token", fullConsent);

        ownerCheckResult = false;
        PassportFullHistoryDto buyerView = service.getFullHistory(passportUuid, 2L, "valid-full-token").orElseThrow();
        List<Long> buyerIds = buyerView.events().stream().map(PassportEventDto::id).toList();
        assertTrue(buyerIds.containsAll(List.of(1L, 2L, 3L)));
        assertFalse(buyerIds.contains(4L), "FULL_HISTORY consent must never leak OWNER_ONLY");
        assertFalse(buyerIds.contains(5L), "FULL_HISTORY consent must never leak SYSTEM_ONLY");

        // MAINTENANCE_ONLY scope excludes CONSENT_REQUIRED INSPECTION
        fullConsent.setScope(ConsentScope.MAINTENANCE_ONLY);
        PassportFullHistoryDto maintView = service.getFullHistory(passportUuid, 2L, "valid-full-token").orElseThrow();
        List<Long> maintIds = maintView.events().stream().map(PassportEventDto::id).toList();
        assertTrue(maintIds.containsAll(List.of(1L, 2L)));
        assertFalse(maintIds.contains(3L), "MAINTENANCE_ONLY must exclude CONSENT_REQUIRED INSPECTION");
        assertFalse(maintIds.contains(4L));
        assertFalse(maintIds.contains(5L));

        // Active owner without consent token sees OWNER_ONLY but never SYSTEM_ONLY
        ownerCheckResult = true;
        PassportFullHistoryDto ownerView = service.getFullHistory(passportUuid, 1L, null).orElseThrow();
        List<Long> ownerIds = ownerView.events().stream().map(PassportEventDto::id).toList();
        assertTrue(ownerIds.containsAll(List.of(1L, 2L, 3L, 4L)));
        assertFalse(ownerIds.contains(5L), "Even active owner must not receive SYSTEM_ONLY via history API");
    }

    @Test
    @DisplayName("Expired, revoked, or mismatched passport consent tokens are rejected")
    void invalidConsentTokensAreRejected() {
        PassportAccessConsent expired = new PassportAccessConsent();
        expired.setPassportId(1L);
        expired.setStatus(ConsentStatus.ACTIVE);
        expired.setExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));
        stubConsents.put("expired", expired);

        PassportAccessConsent revoked = new PassportAccessConsent();
        revoked.setPassportId(1L);
        revoked.setStatus(ConsentStatus.REVOKED);
        revoked.setRevokedAt(Instant.now());
        stubConsents.put("revoked", revoked);

        PassportAccessConsent wrongPassport = new PassportAccessConsent();
        wrongPassport.setPassportId(999L);
        wrongPassport.setStatus(ConsentStatus.ACTIVE);
        stubConsents.put("wrong-passport", wrongPassport);

        assertThrows(AccessDeniedException.class, () -> service.getFullHistory(passportUuid, 2L, "expired"));
        assertThrows(AccessDeniedException.class, () -> service.getFullHistory(passportUuid, 2L, "revoked"));
        assertThrows(AccessDeniedException.class, () -> service.getFullHistory(passportUuid, 2L, "wrong-passport"));
    }

    private PassportEvent makeEvent(Long id, PassportEventType type, EventVisibility visibility) {
        PassportEvent e = new PassportEvent();
        e.setId(id);
        e.setPassportId(1L);
        e.setEventType(type);
        e.setEventDate(LocalDate.now());
        e.setVisibility(visibility);
        e.setSourceType(EventSourceType.DEALER_SERVICE);
        e.setVerificationStatus(EventVerificationStatus.VERIFIED);
        e.setTitle("Event " + id);
        return e;
    }

    @FunctionalInterface
    private interface StubInvocation {
        Object invoke(java.lang.reflect.Method method, Object[] args);
    }

    @SuppressWarnings("unchecked")
    private <T> T proxy(Class<T> iface, StubInvocation handler) {
        return (T) Proxy.newProxyInstance(
            iface.getClassLoader(),
            new Class<?>[]{iface},
            (p, method, args) -> handler.invoke(method, args)
        );
    }
}
