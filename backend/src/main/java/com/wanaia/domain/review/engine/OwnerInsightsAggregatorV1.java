package com.wanaia.domain.review.engine;

import com.wanaia.domain.decision.calculator.AlgorithmVersion;
import com.wanaia.domain.review.dto.OwnerInsightsReportDto;
import com.wanaia.domain.review.model.ProductReview;
import com.wanaia.domain.review.model.ReviewStatus;
import com.wanaia.domain.review.model.ReviewVerificationStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
public class OwnerInsightsAggregatorV1 {

    private static final double PRIOR_MEAN = 7.0;
    private static final double PRIOR_WEIGHT = 2.0;

    public OwnerInsightsReportDto aggregate(Long productId, List<ProductReview> allReviews) {
        List<ProductReview> reviews = (allReviews != null)
            ? allReviews.stream().filter(r -> r.getStatus() == ReviewStatus.PUBLISHED).toList()
            : List.of();

        int n = reviews.size();
        if (n == 0) {
            return new OwnerInsightsReportDto(
                AlgorithmVersion.OWNER_INSIGHTS_V1,
                productId,
                0,
                0,
                BigDecimal.ZERO,
                null,
                null,
                null,
                null,
                null,
                null,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "INSUFFICIENT_DATA",
                List.of(),
                List.of(),
                Instant.now()
            );
        }

        long verifiedCount = reviews.stream()
            .filter(r -> r.getVerificationStatus() == ReviewVerificationStatus.VERIFIED_OWNER)
            .count();
        BigDecimal verifiedRatio = BigDecimal.valueOf((double) verifiedCount / n).setScale(2, RoundingMode.HALF_UP);

        // Bayesian overall consensus
        double sumOverall = reviews.stream().mapToDouble(r -> r.getOverallRating().doubleValue()).sum();
        double bayesianOverall = (PRIOR_WEIGHT * PRIOR_MEAN + sumOverall) / (PRIOR_WEIGHT + n);

        // Dimensions
        BigDecimal avgReliability = computeBayesianDimension(reviews.stream().map(ProductReview::getReliabilityRating).toList(), n);
        BigDecimal avgComfort = computeBayesianDimension(reviews.stream().map(ProductReview::getComfortRating).toList(), n);
        BigDecimal avgPerformance = computeBayesianDimension(reviews.stream().map(ProductReview::getPerformanceRating).toList(), n);
        BigDecimal avgConsumptionRating = computeBayesianDimension(reviews.stream().map(ProductReview::getRealWorldConsumptionRating).toList(), n);

        // Real-world consumption average metric (L/100km or kWh)
        List<BigDecimal> consumptionMetrics = reviews.stream()
            .map(ProductReview::getReportedConsumptionMetric)
            .filter(c -> c != null && c.compareTo(BigDecimal.ZERO) > 0)
            .toList();
        BigDecimal avgReportedConsumption = null;
        if (!consumptionMetrics.isEmpty()) {
            double cSum = consumptionMetrics.stream().mapToDouble(BigDecimal::doubleValue).sum();
            avgReportedConsumption = BigDecimal.valueOf(cSum / consumptionMetrics.size()).setScale(2, RoundingMode.HALF_UP);
        }

        // Recommendation rate
        long recommendedCount = reviews.stream().filter(ProductReview::isRecommended).count();
        BigDecimal recRate = BigDecimal.valueOf((double) recommendedCount / n * 100.0).setScale(1, RoundingMode.HALF_UP);

        // Confidence calculation
        double confidence = Math.min(0.98, 0.45 + n * 0.08 + verifiedRatio.doubleValue() * 0.15);
        BigDecimal confLevel = BigDecimal.valueOf(confidence).setScale(2, RoundingMode.HALF_UP);

        String dataSufficiency = (n >= 5) ? "SUFFICIENT" : "PARTIAL";

        List<String> strengths = new ArrayList<>();
        List<String> weaknesses = new ArrayList<>();

        if (avgReliability != null && avgReliability.compareTo(BigDecimal.valueOf(8.0)) >= 0) {
            strengths.add("High owner-verified mechanical reliability");
        }
        if (avgConsumptionRating != null && avgConsumptionRating.compareTo(BigDecimal.valueOf(8.0)) >= 0) {
            strengths.add("Excellent real-world fuel/energy efficiency reported by daily drivers");
        }
        if (avgComfort != null && avgComfort.compareTo(BigDecimal.valueOf(8.0)) >= 0) {
            strengths.add("Praised for cabin comfort and suspension quality on long journeys");
        }
        if (avgPerformance != null && avgPerformance.compareTo(BigDecimal.valueOf(8.0)) >= 0) {
            strengths.add("Responsive powertrain and dynamic road handling");
        }

        if (avgComfort != null && avgComfort.compareTo(BigDecimal.valueOf(6.5)) < 0) {
            weaknesses.add("Lower comfort scores noted by urban commuters on uneven pavement");
        }
        if (avgConsumptionRating != null && avgConsumptionRating.compareTo(BigDecimal.valueOf(6.5)) < 0) {
            weaknesses.add("Real-world consumption higher than catalog test cycles in heavy traffic");
        }

        return new OwnerInsightsReportDto(
            AlgorithmVersion.OWNER_INSIGHTS_V1,
            productId,
            n,
            (int) verifiedCount,
            verifiedRatio,
            BigDecimal.valueOf(bayesianOverall).setScale(1, RoundingMode.HALF_UP),
            avgReliability,
            avgComfort,
            avgPerformance,
            avgConsumptionRating,
            avgReportedConsumption,
            recRate,
            confLevel,
            dataSufficiency,
            strengths,
            weaknesses,
            Instant.now()
        );
    }

    private BigDecimal computeBayesianDimension(List<BigDecimal> values, int totalN) {
        List<BigDecimal> nonNulls = values.stream().filter(v -> v != null && v.compareTo(BigDecimal.ZERO) > 0).toList();
        if (nonNulls.isEmpty()) return null;

        double sum = nonNulls.stream().mapToDouble(BigDecimal::doubleValue).sum();
        double bayesian = (PRIOR_WEIGHT * PRIOR_MEAN + sum) / (PRIOR_WEIGHT + nonNulls.size());
        return BigDecimal.valueOf(bayesian).setScale(1, RoundingMode.HALF_UP);
    }
}
