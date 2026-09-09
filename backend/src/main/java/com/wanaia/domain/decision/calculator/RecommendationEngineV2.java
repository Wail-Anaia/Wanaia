package com.wanaia.domain.decision.calculator;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wanaia.domain.decision.model.*;
import com.wanaia.domain.decision.util.SnapshotHasher;
import com.wanaia.domain.mobility.dto.MobilityProductDetailDto;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Component
public class RecommendationEngineV2 {

    private final GlobalScoreCalculatorV1 globalScoreCalculator;
    private final PersonalFitScoreCalculatorV2 personalFitCalculatorV2;
    private final TcoCalculatorV1 tcoCalculator;
    private final ExplanationEngineV1 explanationEngine;
    private final ObjectMapper objectMapper;

    public RecommendationEngineV2(
        GlobalScoreCalculatorV1 globalScoreCalculator,
        PersonalFitScoreCalculatorV2 personalFitCalculatorV2,
        TcoCalculatorV1 tcoCalculator,
        ExplanationEngineV1 explanationEngine,
        ObjectMapper objectMapper
    ) {
        this.globalScoreCalculator = globalScoreCalculator;
        this.personalFitCalculatorV2 = personalFitCalculatorV2;
        this.tcoCalculator = tcoCalculator;
        this.explanationEngine = explanationEngine;
        this.objectMapper = objectMapper;
    }

    public RecommendationOutput evaluateAndRank(RecommendationInput input) {
        if (input == null || input.userProfile() == null || input.candidateProducts() == null) {
            throw new IllegalArgumentException("RecommendationInput, userProfile, and candidateProducts must not be null");
        }

        MarketContext market = (input.marketContext() != null) ? input.marketContext() : MarketContext.morocco();
        List<RankedRecommendation> eligibleRecommendations = new ArrayList<>();
        int totalEvaluated = input.candidateProducts().size();
        int qualifiedCount = 0;

        for (MobilityProductDetailDto product : input.candidateProducts()) {
            BigDecimal price = (product.safetyRatingNcap() != null)
                ? BigDecimal.valueOf(300000.00)
                : BigDecimal.valueOf(250000.00);

            Double consumption = (product.powertrain() != null && product.powertrain().wltpConsumptionMetric() != null)
                ? product.powertrain().wltpConsumptionMetric().doubleValue()
                : 6.0;

            Double accel = (product.powertrain() != null && product.powertrain().acceleration0100S() != null)
                ? product.powertrain().acceleration0100S().doubleValue()
                : 9.5;

            Double ncap = (product.safetyRatingNcap() != null) ? product.safetyRatingNcap().doubleValue() : null;

            // 1. Calculate Global Score
            GlobalScoreInput globalIn = new GlobalScoreInput(
                product.id(),
                product.variantName(),
                product.bodyStyle(),
                (product.powertrain() != null) ? product.powertrain().propulsionType() : "ICE",
                price,
                ncap,
                80.0,
                consumption,
                (product.powertrain() != null) ? product.powertrain().combinedPowerHp() : 120,
                accel,
                product.bootCapacityLiters(),
                product.seatCount(),
                0.65,
                Collections.emptyMap()
            );
            GlobalScoreOutput globalOut = globalScoreCalculator.calculate(globalIn);

            // 2. Calculate Personal Fit Score V2 (Strict Eligibility Gating)
            PersonalFitScoreInput fitIn = new PersonalFitScoreInput(
                product.id(),
                product.variantName(),
                product.bodyStyle(),
                (product.powertrain() != null) ? product.powertrain().propulsionType() : "ICE",
                price,
                consumption,
                product.seatCount(),
                2,
                product.bootCapacityLiters(),
                80.0,
                accel,
                input.userProfile()
            );
            PersonalFitScoreOutput fitOut = personalFitCalculatorV2.calculate(fitIn);

            // 3. Calculate 5-Year TCO
            TcoInput tcoIn = new TcoInput(
                product.id(),
                price,
                (input.userProfile().getAnnualMileageKm() != null) ? input.userProfile().getAnnualMileageKm() : 15000,
                consumption,
                (product.powertrain() != null) ? product.powertrain().propulsionType() : "ICE",
                8,
                BigDecimal.valueOf(1500.00),
                market
            );
            TcoOutput tcoOut = tcoCalculator.calculate(tcoIn);
            TcoOutput.TcoHorizonBreakdown fiveYear = tcoOut.horizons().get(5);

            // 4. In V2, only ELIGIBLE candidates are placed into recommended rankings
            if (fitOut.meetsHardConstraints()) {
                qualifiedCount++;

                BigDecimal blended = fitOut.fitScoreValue().multiply(BigDecimal.valueOf(0.70))
                    .add(globalOut.scoreValue().multiply(BigDecimal.valueOf(0.30)))
                    .setScale(2, RoundingMode.HALF_UP);

                List<ScoreExplanationItem> reasons = new ArrayList<>(fitOut.reasonsWhyFits());
                reasons.addAll(globalOut.explanations());
                List<ScoreExplanationItem> tradeOffs = new ArrayList<>(fitOut.reasonsWhyDoesNotFit());

                eligibleRecommendations.add(new RankedRecommendation(
                    product.id(),
                    product.brandName(),
                    product.modelName(),
                    product.variantName(),
                    0,
                    blended,
                    fitOut.fitScoreValue(),
                    globalOut.scoreValue(),
                    fiveYear.totalTco(),
                    fiveYear.monthlyAverageCost(),
                    true,
                    Collections.emptyList(),
                    reasons,
                    tradeOffs
                ));
            }
        }

        // Sort by blended score descending
        eligibleRecommendations.sort((a, b) -> b.blendedScore().compareTo(a.blendedScore()));

        // Assign Ranks to eligible recommendations
        List<RankedRecommendation> finalRanked = new ArrayList<>();
        for (int i = 0; i < eligibleRecommendations.size(); i++) {
            RankedRecommendation r = eligibleRecommendations.get(i);
            finalRanked.add(new RankedRecommendation(
                r.productId(),
                r.brandName(),
                r.modelName(),
                r.variantName(),
                i + 1,
                r.blendedScore(),
                r.personalFitScore(),
                r.globalScore(),
                r.fiveYearTco(),
                r.monthlyTco(),
                r.meetsHardConstraints(),
                r.violatedConstraints(),
                r.reasonsWhyRecommended(),
                r.tradeOffs()
            ));
        }

        // Generate Comparison Rationale
        String comparisonRationale = (finalRanked.size() >= 2)
            ? explanationEngine.generateComparisonRationale(
                finalRanked.get(0).brandName() + " " + finalRanked.get(0).modelName(),
                finalRanked.get(0).blendedScore().doubleValue(),
                finalRanked.get(1).brandName() + " " + finalRanked.get(1).modelName(),
                finalRanked.get(1).blendedScore().doubleValue(),
                "closer alignment with operational commute and passenger requirements"
            )
            : (finalRanked.size() == 1
                ? finalRanked.get(0).brandName() + " " + finalRanked.get(0).modelName() + " uniquely satisfies all mandatory profile constraints."
                : "No candidate vehicles satisfied all mandatory profile constraints.");

        String rawJson;
        try {
            rawJson = objectMapper.writeValueAsString(input);
        } catch (JsonProcessingException e) {
            rawJson = "{\"userId\":" + input.userId() + "}";
        }
        String snapshotHash = SnapshotHasher.sha256Hex(rawJson);

        return new RecommendationOutput(
            input.userId(),
            market.marketCode(),
            AlgorithmVersion.RECOMMENDATION_V2,
            totalEvaluated,
            qualifiedCount,
            finalRanked,
            comparisonRationale,
            Instant.now(),
            rawJson,
            snapshotHash
        );
    }
}
