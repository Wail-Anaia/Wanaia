package com.wanaia.domain.comparison.engine;

import com.wanaia.domain.comparison.dto.*;
import com.wanaia.domain.decision.calculator.AlgorithmVersion;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Component
public class ComparisonEngineV1 {

    public static final String VERSION = AlgorithmVersion.COMPARISON_V1;

    public List<DimensionComparisonDto> computeDimensionDeltas(List<ComparedProductDto> products) {
        if (products == null || products.size() < 2) {
            return Collections.emptyList();
        }

        List<DimensionComparisonDto> dimensions = new ArrayList<>();

        // 1. DIMENSION: Pricing & Financials
        List<MetricDeltaDto> financialMetrics = new ArrayList<>();
        financialMetrics.add(compareNumericMetric(
            "PURCHASE_PRICE", "Base MSRP", products.get(0).currencyCode(),
            products, p -> (p.basePrice() != null) ? p.basePrice().doubleValue() : null, true
        ));
        financialMetrics.add(compareNumericMetric(
            "FIVE_YEAR_TCO", "5-Year Total Cost of Ownership", products.get(0).currencyCode(),
            products, p -> (p.fiveYearTco() != null) ? p.fiveYearTco().totalTco().doubleValue() : null, true
        ));
        financialMetrics.add(compareNumericMetric(
            "MONTHLY_TCO", "Estimated Monthly Running Cost", products.get(0).currencyCode() + "/mo",
            products, p -> (p.fiveYearTco() != null) ? p.fiveYearTco().monthlyAverageCost().doubleValue() : null, true
        ));
        dimensions.add(new DimensionComparisonDto("FINANCIALS", "Pricing & Ownership Economics", financialMetrics));

        // 2. DIMENSION: Powertrain & Performance
        List<MetricDeltaDto> performanceMetrics = new ArrayList<>();
        performanceMetrics.add(compareNumericMetric(
            "POWER_HP", "Combined Power", "hp",
            products, p -> (p.powerHp() != null) ? p.powerHp().doubleValue() : null, false
        ));
        performanceMetrics.add(compareNumericMetric(
            "TORQUE_NM", "Combined Torque", "Nm",
            products, p -> (p.torqueNm() != null) ? p.torqueNm().doubleValue() : null, false
        ));
        performanceMetrics.add(compareNumericMetric(
            "ACCELERATION", "0-100 km/h Acceleration", "sec",
            products, ComparedProductDto::acceleration0100s, true
        ));
        dimensions.add(new DimensionComparisonDto("PERFORMANCE", "Powertrain & Dynamics", performanceMetrics));

        // 3. DIMENSION: Efficiency & Environment
        List<MetricDeltaDto> efficiencyMetrics = new ArrayList<>();
        efficiencyMetrics.add(compareNumericMetric(
            "CONSUMPTION", "Fuel/Energy Consumption", "L/100km or kWh",
            products, ComparedProductDto::fuelConsumptionMetric, true
        ));
        if (products.stream().anyMatch(p -> p.electricRangeKm() != null && p.electricRangeKm() > 0)) {
            efficiencyMetrics.add(compareNumericMetric(
                "ELECTRIC_RANGE", "WLTP Electric Range", "km",
                products, ComparedProductDto::electricRangeKm, false
            ));
        }
        dimensions.add(new DimensionComparisonDto("EFFICIENCY", "Efficiency & Range", efficiencyMetrics));

        // 4. DIMENSION: Practicality & Space
        List<MetricDeltaDto> practicalityMetrics = new ArrayList<>();
        practicalityMetrics.add(compareNumericMetric(
            "BOOT_SPACE", "Cargo Volume (Boot)", "Liters",
            products, p -> (p.bootCapacityLiters() != null) ? p.bootCapacityLiters().doubleValue() : null, false
        ));
        practicalityMetrics.add(compareNumericMetric(
            "SEATS", "Passenger Capacity", "Seats",
            products, p -> (p.seatCount() != null) ? p.seatCount().doubleValue() : null, false
        ));
        dimensions.add(new DimensionComparisonDto("PRACTICALITY", "Cabin & Practicality", practicalityMetrics));

        // 5. DIMENSION: Intelligence Scores
        List<MetricDeltaDto> intelligenceMetrics = new ArrayList<>();
        intelligenceMetrics.add(compareNumericMetric(
            "WANAIA_GLOBAL_SCORE", "WANAIA Global Score", "/100",
            products, p -> (p.globalScore() != null) ? p.globalScore().scoreValue().doubleValue() : null, false
        ));
        if (products.stream().anyMatch(p -> p.personalFitScore() != null)) {
            intelligenceMetrics.add(compareNumericMetric(
                "PERSONAL_FIT_SCORE", "Personal Profile Fit", "/100",
                products, p -> (p.personalFitScore() != null) ? p.personalFitScore().fitScoreValue().doubleValue() : null, false
            ));
        }
        dimensions.add(new DimensionComparisonDto("INTELLIGENCE", "WANAIA Intelligence Ratings", intelligenceMetrics));

        return dimensions;
    }

    public String generateOverallVerdict(List<ComparedProductDto> products) {
        if (products == null || products.isEmpty()) return "No products to compare.";
        if (products.size() == 1) return products.get(0).brandName() + " " + products.get(0).modelName() + " selected.";

        ComparedProductDto first = products.get(0);
        ComparedProductDto second = products.get(1);

        Double score1 = (first.globalScore() != null) ? first.globalScore().scoreValue().doubleValue() : 0.0;
        Double score2 = (second.globalScore() != null) ? second.globalScore().scoreValue().doubleValue() : 0.0;

        if (Math.abs(score1 - score2) < 2.0) {
            return String.format(
                "%s %s and %s %s offer closely matched overall capability (Scores: %.1f vs %.1f). Key trade-off revolves around fuel efficiency vs acceleration dynamics.",
                first.brandName(), first.modelName(), second.brandName(), second.modelName(), score1, score2
            );
        } else if (score1 > score2) {
            return String.format(
                "%s %s leads overall with higher WANAIA Score (%.1f vs %.1f), delivering superior benchmark performance in its segment.",
                first.brandName(), first.modelName(), score1, score2
            );
        } else {
            return String.format(
                "%s %s leads overall with higher WANAIA Score (%.1f vs %.1f), delivering superior benchmark performance in its segment.",
                second.brandName(), second.modelName(), score2, score1
            );
        }
    }

    private MetricDeltaDto compareNumericMetric(
        String metricKey,
        String label,
        String unit,
        List<ComparedProductDto> products,
        java.util.function.Function<ComparedProductDto, Double> extractor,
        boolean lowerIsBetter
    ) {
        Map<Long, String> values = new LinkedHashMap<>();
        Long winnerId = null;
        Double bestVal = null;
        Double secondBestVal = null;

        for (ComparedProductDto p : products) {
            Double val = extractor.apply(p);
            if (val != null) {
                values.put(p.productId(), String.format(Locale.US, "%.1f %s", val, unit != null ? unit : ""));
                if (bestVal == null) {
                    bestVal = val;
                    winnerId = p.productId();
                } else {
                    boolean isBetter = lowerIsBetter ? (val < bestVal) : (val > bestVal);
                    if (isBetter) {
                        secondBestVal = bestVal;
                        bestVal = val;
                        winnerId = p.productId();
                    } else if (secondBestVal == null || (lowerIsBetter ? (val < secondBestVal) : (val > secondBestVal))) {
                        secondBestVal = val;
                    }
                }
            } else {
                values.put(p.productId(), "N/A");
            }
        }

        String advantageDesc = "Identical / Equal capability";
        if (winnerId != null && bestVal != null && secondBestVal != null && !bestVal.equals(secondBestVal)) {
            double delta = Math.abs(bestVal - secondBestVal);
            double pct = (secondBestVal > 0) ? (delta / secondBestVal) * 100.0 : 0.0;
            advantageDesc = String.format(Locale.US, "+%.1f %s advantage (%.1f%% better)", delta, unit != null ? unit : "", pct);
        }

        return new MetricDeltaDto(
            metricKey,
            label,
            unit,
            values,
            winnerId,
            advantageDesc,
            lowerIsBetter
        );
    }
}
