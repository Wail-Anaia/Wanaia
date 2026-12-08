package com.wanaia.domain.passport.engine;

import com.wanaia.domain.decision.calculator.AlgorithmVersion;
import com.wanaia.domain.passport.dto.PassportTrustReportDto;
import com.wanaia.domain.passport.model.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Component
public class PassportTrustCalculatorV1 {

    public PassportTrustReportDto calculateTrust(
        VehiclePassport passport,
        List<PassportEvent> events,
        List<PassportDocument> documents
    ) {
        if (passport == null) {
            throw new IllegalArgumentException("VehiclePassport must not be null.");
        }

        List<PassportEvent> safeEvents = (events != null) ? new ArrayList<>(events) : new ArrayList<>();
        List<PassportDocument> safeDocs = (documents != null) ? documents : List.of();
        List<String> explanations = new ArrayList<>();

        // Sort events chronologically
        safeEvents.sort(Comparator.comparing(PassportEvent::getEventDate));

        // 1. Event Coverage (Max 30)
        double coverageScore = 0.0;
        boolean hasRegistration = safeEvents.stream().anyMatch(e -> e.getEventType() == PassportEventType.REGISTRATION);
        long serviceCount = safeEvents.stream().filter(e -> e.getEventType() == PassportEventType.SERVICE).count();
        long inspectionCount = safeEvents.stream().filter(e -> e.getEventType() == PassportEventType.INSPECTION).count();

        if (hasRegistration) {
            coverageScore += 10.0;
            explanations.add("Initial registration event officially recorded (+10 pts)");
        } else {
            explanations.add("Missing initial registration record");
        }

        double servicePts = Math.min(15.0, serviceCount * 3.0);
        coverageScore += servicePts;
        if (serviceCount > 0) {
            explanations.add(String.format("%d service events recorded (+%.0f pts)", serviceCount, servicePts));
        }

        double inspectionPts = Math.min(5.0, inspectionCount * 2.5);
        coverageScore += inspectionPts;
        if (inspectionCount > 0) {
            explanations.add(String.format("%d technical inspection events recorded (+%.0f pts)", inspectionCount, inspectionPts));
        }

        // 2. Mileage Continuity & Anomaly Detection (Max 30)
        double continuityScore = 30.0;
        boolean anomalyFound = false;
        int lastMileage = -1;

        for (PassportEvent event : safeEvents) {
            if (event.getMileageKm() != null && event.getMileageKm() > 0) {
                if (lastMileage != -1 && event.getMileageKm() < lastMileage) {
                    anomalyFound = true;
                    event.setAnomaly(true);
                    event.setAnomalyDetails(String.format("Mileage rollback detected: %d km recorded after %d km on previous event.",
                        event.getMileageKm(), lastMileage));
                    explanations.add(String.format("CRITICAL: Mileage rollback anomaly detected (%d km after %d km) - 25 pt penalty",
                        event.getMileageKm(), lastMileage));
                }
                lastMileage = Math.max(lastMileage, event.getMileageKm());
            }
        }

        if (anomalyFound) {
            continuityScore = 5.0; // Heavily penalize
            passport.setHasMileageRollbackAnomaly(true);
        } else if (safeEvents.isEmpty()) {
            continuityScore = 10.0;
            explanations.add("Insufficient mileage event history for continuity assessment");
        } else {
            explanations.add("Clean chronological mileage progression with no anomalies (+30 pts)");
        }

        // 3. Verification Ratio (Max 25)
        double verificationScore = 0.0;
        if (!safeEvents.isEmpty()) {
            long verifiedCount = safeEvents.stream()
                .filter(e -> e.getVerificationStatus() == EventVerificationStatus.VERIFIED)
                .count();
            double ratio = (double) verifiedCount / safeEvents.size();
            verificationScore = ratio * 25.0;
            explanations.add(String.format("%.0f%% of timeline events verified by authorized partners/registries (+%.1f pts)",
                ratio * 100.0, verificationScore));
        }

        // 4. Document Backing (Max 15)
        double docScore = 0.0;
        long verifiedDocs = safeDocs.stream().filter(PassportDocument::isVerified).count();
        docScore = Math.min(15.0, verifiedDocs * 5.0);
        if (verifiedDocs > 0) {
            explanations.add(String.format("%d verified supporting documents attached (+%.0f pts)", verifiedDocs, docScore));
        }

        double totalScore = Math.max(0.0, Math.min(100.0, coverageScore + continuityScore + verificationScore + docScore));
        if (anomalyFound) {
            totalScore = Math.min(50.0, totalScore); // Cap total score at 50 if rollback exists
        }

        BigDecimal finalTrustScore = BigDecimal.valueOf(totalScore).setScale(2, RoundingMode.HALF_UP);

        // Confidence Calculation (Based on density of verifiable events)
        double confidence = Math.min(0.98, 0.40 + safeEvents.size() * 0.10 + safeDocs.size() * 0.05);
        if (anomalyFound) confidence = 0.95; // High confidence in the negative anomaly finding
        BigDecimal finalConfidence = BigDecimal.valueOf(confidence).setScale(2, RoundingMode.HALF_UP);

        // Tier Determination
        PassportVerificationTier tier;
        if (totalScore >= 90.0 && !anomalyFound) {
            tier = PassportVerificationTier.PLATINUM;
        } else if (totalScore >= 75.0 && !anomalyFound) {
            tier = PassportVerificationTier.GOLD;
        } else if (totalScore >= 55.0 && !anomalyFound) {
            tier = PassportVerificationTier.SILVER;
        } else if (totalScore >= 30.0) {
            tier = PassportVerificationTier.BRONZE;
        } else {
            tier = PassportVerificationTier.UNVERIFIED;
        }

        // Update passport model trust state
        passport.setPassportTrustScore(finalTrustScore);
        passport.setTrustConfidenceLevel(finalConfidence);
        passport.setTrustTier(tier);

        return new PassportTrustReportDto(
            AlgorithmVersion.PASSPORT_TRUST_V1,
            passport.getId(),
            finalTrustScore,
            finalConfidence,
            tier,
            anomalyFound,
            BigDecimal.valueOf(coverageScore).setScale(2, RoundingMode.HALF_UP),
            BigDecimal.valueOf(continuityScore).setScale(2, RoundingMode.HALF_UP),
            BigDecimal.valueOf(verificationScore).setScale(2, RoundingMode.HALF_UP),
            explanations,
            Instant.now()
        );
    }
}
