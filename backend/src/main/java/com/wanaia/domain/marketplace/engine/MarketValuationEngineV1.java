package com.wanaia.domain.marketplace.engine;

import com.wanaia.domain.decision.calculator.AlgorithmVersion;
import com.wanaia.domain.marketplace.dto.MarketValuationReportDto;
import com.wanaia.domain.marketplace.dto.MarketValuationRequest;
import com.wanaia.domain.marketplace.model.VehicleCondition;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.Year;
import java.util.*;

@Component
public class MarketValuationEngineV1 {

    public MarketValuationReportDto calculateValuation(
        MarketValuationRequest request,
        BigDecimal canonicalMsrp,
        String variantName,
        List<BigDecimal> observedComparablePrices
    ) {
        if (request == null || canonicalMsrp == null || canonicalMsrp.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valid valuation request and canonical MSRP are required.");
        }

        int currentYear = Year.now().getValue();
        int regYear = request.registrationYear() != null ? request.registrationYear() : currentYear;
        int ageYears = Math.max(0, currentYear - regYear);

        // 1. Base Age Depreciation Curve
        double retentionRate = calculateRetentionCurve(ageYears);
        BigDecimal ageDepreciatedValue = canonicalMsrp.multiply(BigDecimal.valueOf(retentionRate));

        // 2. Mileage Delta Adjustment (Benchmark: 15,000 km / year)
        int expectedMileage = Math.max(1, ageYears) * 15000;
        int actualMileage = request.mileageKm() != null ? request.mileageKm() : expectedMileage;
        int mileageDeltaKm = actualMileage - expectedMileage;

        // Rate: 0.50 per km delta (capped at 20% of depreciated value)
        BigDecimal mileageAdjustment = BigDecimal.valueOf(mileageDeltaKm * -0.50);
        BigDecimal maxMileageDiscount = ageDepreciatedValue.multiply(BigDecimal.valueOf(0.20));
        if (mileageAdjustment.abs().compareTo(maxMileageDiscount) > 0) {
            mileageAdjustment = (mileageAdjustment.compareTo(BigDecimal.ZERO) > 0)
                ? maxMileageDiscount
                : maxMileageDiscount.negate();
        }

        // 3. Condition Adjustment
        BigDecimal conditionAdjustment = BigDecimal.ZERO;
        if (request.condition() == VehicleCondition.CERTIFIED_PRE_OWNED) {
            conditionAdjustment = ageDepreciatedValue.multiply(BigDecimal.valueOf(0.05)); // +5% premium
        }

        // Model Estimated Value
        BigDecimal modelFairValue = ageDepreciatedValue
            .add(mileageAdjustment)
            .add(conditionAdjustment)
            .setScale(2, RoundingMode.HALF_UP);

        // Ensure fair value does not drop below 20% of MSRP
        BigDecimal valueFloor = canonicalMsrp.multiply(BigDecimal.valueOf(0.20));
        if (modelFairValue.compareTo(valueFloor) < 0) {
            modelFairValue = valueFloor;
        }

        // 4. Observed Market Statistics (Sample Size N)
        int sampleCount = (observedComparablePrices != null) ? observedComparablePrices.size() : 0;
        BigDecimal medianObserved = null;
        BigDecimal p25Observed = null;
        BigDecimal p75Observed = null;
        String dataSufficiency = (sampleCount >= 5) ? "SUFFICIENT" : "INSUFFICIENT_DATA";
        String confidenceLevel;
        BigDecimal finalEstimatedValue;

        if (sampleCount >= 5) {
            List<BigDecimal> sorted = new ArrayList<>(observedComparablePrices);
            Collections.sort(sorted);
            medianObserved = sorted.get(sampleCount / 2);
            p25Observed = sorted.get((int) (sampleCount * 0.25));
            p75Observed = sorted.get((int) (sampleCount * 0.75));

            // Weighted blend: 60% observed median + 40% algorithmic model
            finalEstimatedValue = medianObserved.multiply(BigDecimal.valueOf(0.60))
                .add(modelFairValue.multiply(BigDecimal.valueOf(0.40)))
                .setScale(2, RoundingMode.HALF_UP);
            confidenceLevel = "HIGH";
        } else if (sampleCount > 0) {
            List<BigDecimal> sorted = new ArrayList<>(observedComparablePrices);
            Collections.sort(sorted);
            medianObserved = sorted.get(sampleCount / 2);
            p25Observed = sorted.get(0);
            p75Observed = sorted.get(sampleCount - 1);
            finalEstimatedValue = modelFairValue;
            confidenceLevel = "MEDIUM";
        } else {
            finalEstimatedValue = modelFairValue;
            confidenceLevel = "LOW";
        }

        BigDecimal lowRange = finalEstimatedValue.multiply(BigDecimal.valueOf(0.93)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal highRange = finalEstimatedValue.multiply(BigDecimal.valueOf(1.07)).setScale(2, RoundingMode.HALF_UP);

        // 5. Deal Score Evaluation against Valuation
        BigDecimal computedDealScore = null;
        String computedDealRating = "INSUFFICIENT_DATA";

        if (request.askingPrice() != null && request.askingPrice().compareTo(BigDecimal.ZERO) > 0) {
            if ("SUFFICIENT".equals(dataSufficiency)) {
                double deltaPct = (finalEstimatedValue.doubleValue() - request.askingPrice().doubleValue()) / finalEstimatedValue.doubleValue() * 100.0;
                if (deltaPct >= 10.0) {
                    computedDealRating = "GREAT_DEAL";
                    computedDealScore = BigDecimal.valueOf(Math.min(100.0, 85.0 + (deltaPct - 10.0) * 1.5)).setScale(2, RoundingMode.HALF_UP);
                } else if (deltaPct >= 3.0) {
                    computedDealRating = "GOOD_DEAL";
                    computedDealScore = BigDecimal.valueOf(75.0 + (deltaPct - 3.0) * 1.4).setScale(2, RoundingMode.HALF_UP);
                } else if (deltaPct >= -5.0) {
                    computedDealRating = "FAIR_DEAL";
                    computedDealScore = BigDecimal.valueOf(60.0 + (deltaPct + 5.0) * 1.8).setScale(2, RoundingMode.HALF_UP);
                } else {
                    computedDealRating = "OVERPRICED";
                    computedDealScore = BigDecimal.valueOf(Math.max(10.0, 60.0 + (deltaPct + 5.0) * 2.0)).setScale(2, RoundingMode.HALF_UP);
                }
            } else {
                computedDealRating = "INSUFFICIENT_DATA";
                computedDealScore = BigDecimal.valueOf(70.0); // Baseline placeholder with INSUFFICIENT_DATA rating
            }
        }

        Map<String, Object> assumptions = new HashMap<>();
        assumptions.put("canonicalMsrp", canonicalMsrp);
        assumptions.put("retentionRate", retentionRate);
        assumptions.put("ageYears", ageYears);
        assumptions.put("expectedMileageKm", expectedMileage);
        assumptions.put("mileageDeltaKm", mileageDeltaKm);
        assumptions.put("mileageAdjustmentRate", "-0.50 MAD/km");
        assumptions.put("dataClassification", "DEMO_SYNTHETIC");

        return new MarketValuationReportDto(
            AlgorithmVersion.VALUATION_V1,
            request.productId(),
            variantName,
            regYear,
            actualMileage,
            finalEstimatedValue,
            lowRange,
            highRange,
            (request.marketCode() != null && "FRA".equalsIgnoreCase(request.marketCode())) ? "EUR" : "MAD",
            dataSufficiency,
            sampleCount,
            medianObserved,
            p25Observed,
            p75Observed,
            mileageAdjustment.setScale(2, RoundingMode.HALF_UP),
            conditionAdjustment.setScale(2, RoundingMode.HALF_UP),
            confidenceLevel,
            "SYNTHETIC_DEMO",
            computedDealScore,
            computedDealRating,
            Instant.now(),
            assumptions
        );
    }

    private double calculateRetentionCurve(int ageYears) {
        if (ageYears <= 0) return 0.95;
        if (ageYears == 1) return 0.82;
        if (ageYears == 2) return 0.72;
        if (ageYears == 3) return 0.65;
        if (ageYears == 4) return 0.58;
        if (ageYears == 5) return 0.52;
        if (ageYears == 6) return 0.46;
        if (ageYears == 7) return 0.40;
        if (ageYears == 8) return 0.35;
        return Math.max(0.25, 0.35 - (ageYears - 8) * 0.03);
    }
}
