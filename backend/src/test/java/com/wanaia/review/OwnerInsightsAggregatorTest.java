package com.wanaia.review;

import com.wanaia.domain.decision.calculator.AlgorithmVersion;
import com.wanaia.domain.review.dto.OwnerInsightsReportDto;
import com.wanaia.domain.review.engine.OwnerInsightsAggregatorV1;
import com.wanaia.domain.review.model.ProductReview;
import com.wanaia.domain.review.model.ReviewStatus;
import com.wanaia.domain.review.model.ReviewVerificationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OwnerInsightsAggregatorTest {

    private final OwnerInsightsAggregatorV1 aggregator = new OwnerInsightsAggregatorV1();

    @Test
    @DisplayName("Empty reviews returns INSUFFICIENT_DATA and zero confidence")
    void emptyReviewsReturnsInsufficientData() {
        OwnerInsightsReportDto report = aggregator.aggregate(100L, List.of());

        assertThat(report.algorithmVersion()).isEqualTo(AlgorithmVersion.OWNER_INSIGHTS_V1);
        assertThat(report.dataSufficiency()).isEqualTo("INSUFFICIENT_DATA");
        assertThat(report.sampleSize()).isEqualTo(0);
        assertThat(report.verifiedOwnerCount()).isEqualTo(0);
        assertThat(report.confidenceLevel()).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Bayesian consensus smooths small sample reviews towards prior mean")
    void bayesianConsensusSmoothsSmallSample() {
        ProductReview r1 = new ProductReview();
        r1.setStatus(ReviewStatus.PUBLISHED);
        r1.setVerificationStatus(ReviewVerificationStatus.VERIFIED_OWNER);
        r1.setOverallRating(BigDecimal.valueOf(10.0));
        r1.setReliabilityRating(BigDecimal.valueOf(10.0));
        r1.setComfortRating(BigDecimal.valueOf(9.0));
        r1.setPerformanceRating(BigDecimal.valueOf(9.5));
        r1.setRealWorldConsumptionRating(BigDecimal.valueOf(8.5));
        r1.setReportedConsumptionMetric(BigDecimal.valueOf(5.4));
        r1.setRecommended(true);

        ProductReview r2 = new ProductReview();
        r2.setStatus(ReviewStatus.PUBLISHED);
        r2.setVerificationStatus(ReviewVerificationStatus.VERIFIED_OWNER);
        r2.setOverallRating(BigDecimal.valueOf(9.0));
        r2.setReliabilityRating(BigDecimal.valueOf(9.0));
        r2.setComfortRating(BigDecimal.valueOf(8.5));
        r2.setPerformanceRating(BigDecimal.valueOf(9.0));
        r2.setRealWorldConsumptionRating(BigDecimal.valueOf(8.0));
        r2.setReportedConsumptionMetric(BigDecimal.valueOf(5.6));
        r2.setRecommended(true);

        OwnerInsightsReportDto report = aggregator.aggregate(100L, List.of(r1, r2));

        assertThat(report.sampleSize()).isEqualTo(2);
        assertThat(report.verifiedOwnerCount()).isEqualTo(2);
        assertThat(report.verifiedOwnerRatio()).isEqualTo(new BigDecimal("1.00"));
        assertThat(report.dataSufficiency()).isEqualTo("PARTIAL");
        // Sample sum = 19.0, Prior (2 * 7.0 = 14.0). Total (33.0 / 4) = 8.25 -> 8.3
        assertThat(report.consensusOverallRating()).isEqualTo(new BigDecimal("8.3"));
        assertThat(report.averageReportedConsumption()).isEqualTo(new BigDecimal("5.50"));
        assertThat(report.recommendationRatePct()).isEqualTo(new BigDecimal("100.0"));
        assertThat(report.keyStrengths()).isNotEmpty();
    }
}
