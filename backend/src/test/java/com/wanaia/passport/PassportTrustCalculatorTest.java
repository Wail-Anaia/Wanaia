package com.wanaia.passport;

import com.wanaia.domain.passport.dto.PassportTrustReportDto;
import com.wanaia.domain.passport.engine.PassportTrustCalculatorV1;
import com.wanaia.domain.passport.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PassportTrustCalculatorTest {

    private final PassportTrustCalculatorV1 calculator = new PassportTrustCalculatorV1();

    @Test
    @DisplayName("Should evaluate GOLD tier passport for complete verified timeline")
    void shouldEvaluateGoldTierPassport() {
        VehiclePassport passport = new VehiclePassport("vin_hash_1", "JTDKN3DU*P0****28", 1L, 1L, 2022);
        passport.setId(1L);

        PassportEvent regEvent = new PassportEvent();
        regEvent.setEventType(PassportEventType.REGISTRATION);
        regEvent.setEventDate(LocalDate.now().minusYears(3));
        regEvent.setMileageKm(0);
        regEvent.setVerificationStatus(EventVerificationStatus.VERIFIED);
        regEvent.setVisibility(EventVisibility.PUBLIC);

        PassportEvent s1 = new PassportEvent();
        s1.setEventType(PassportEventType.SERVICE);
        s1.setEventDate(LocalDate.now().minusYears(2));
        s1.setMileageKm(15000);
        s1.setVerificationStatus(EventVerificationStatus.VERIFIED);
        s1.setVisibility(EventVisibility.PUBLIC);

        PassportEvent s2 = new PassportEvent();
        s2.setEventType(PassportEventType.SERVICE);
        s2.setEventDate(LocalDate.now().minusYears(1));
        s2.setMileageKm(30000);
        s2.setVerificationStatus(EventVerificationStatus.VERIFIED);
        s2.setVisibility(EventVisibility.PUBLIC);

        PassportEvent s3 = new PassportEvent();
        s3.setEventType(PassportEventType.SERVICE);
        s3.setEventDate(LocalDate.now().minusMonths(2));
        s3.setMileageKm(45000);
        s3.setVerificationStatus(EventVerificationStatus.VERIFIED);
        s3.setVisibility(EventVisibility.PUBLIC);

        PassportDocument doc1 = new PassportDocument();
        doc1.setVerified(true);
        doc1.setDocumentType(DocumentType.INVOICE);

        PassportDocument doc2 = new PassportDocument();
        doc2.setVerified(true);
        doc2.setDocumentType(DocumentType.TECHNICAL_CONTROL_CERTIFICATE);

        PassportTrustReportDto report = calculator.calculateTrust(passport, List.of(regEvent, s1, s2, s3), List.of(doc1, doc2));

        assertNotNull(report);
        assertEquals("PASSPORT_TRUST_V1", report.algorithmVersion());
        assertFalse(report.anomalyDetected());
        assertTrue(report.trustScore().compareTo(BigDecimal.valueOf(75.0)) >= 0);
        assertEquals(PassportVerificationTier.GOLD, report.tier());
        assertTrue(report.confidenceLevel().compareTo(BigDecimal.valueOf(0.80)) >= 0);
    }

    @Test
    @DisplayName("Should detect mileage rollback anomaly, penalize score, and flag vehicle")
    void shouldDetectMileageRollbackAnomaly() {
        VehiclePassport passport = new VehiclePassport("vin_hash_2", "VF3UPHNSS*P0****42", 7L, 1L, 2023);
        passport.setId(2L);

        PassportEvent e1 = new PassportEvent();
        e1.setEventType(PassportEventType.SERVICE);
        e1.setEventDate(LocalDate.now().minusYears(1));
        e1.setMileageKm(35000);
        e1.setVerificationStatus(EventVerificationStatus.VERIFIED);

        // Rollback event: 22,000 km recorded 6 months later
        PassportEvent e2 = new PassportEvent();
        e2.setEventType(PassportEventType.SERVICE);
        e2.setEventDate(LocalDate.now().minusMonths(6));
        e2.setMileageKm(22000);
        e2.setVerificationStatus(EventVerificationStatus.VERIFIED);

        PassportTrustReportDto report = calculator.calculateTrust(passport, List.of(e1, e2), List.of());

        assertNotNull(report);
        assertTrue(report.anomalyDetected());
        assertTrue(passport.isHasMileageRollbackAnomaly());
        assertTrue(report.trustScore().compareTo(BigDecimal.valueOf(50.0)) <= 0);
    }

    @Test
    @DisplayName("Should return UNVERIFIED tier when no events are recorded")
    void shouldHandleEmptyEventHistory() {
        VehiclePassport passport = new VehiclePassport("vin_hash_3", "WBA31AY0*N0****99", 3L, 1L, 2024);
        passport.setId(3L);

        PassportTrustReportDto report = calculator.calculateTrust(passport, List.of(), List.of());

        assertNotNull(report);
        assertEquals(PassportVerificationTier.UNVERIFIED, report.tier());
        assertTrue(report.trustScore().compareTo(BigDecimal.valueOf(20.0)) <= 0);
    }
}
