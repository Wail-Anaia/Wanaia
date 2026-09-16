package com.wanaia.domain.marketplace.engine;

import com.wanaia.domain.decision.calculator.AlgorithmVersion;
import com.wanaia.domain.marketplace.model.DealerVerificationLevel;
import com.wanaia.domain.marketplace.model.SellerType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Component
public class MarketplaceRankingAlgorithmV1 {

    public double calculateRankingScore(
        double textRelevance,
        BigDecimal dealScore,
        BigDecimal listingQualityScore,
        Instant publishedAt,
        SellerType sellerType,
        DealerVerificationLevel dealerVerificationLevel
    ) {
        // 1. Text / Filter Relevance (Weight: 40%)
        double relevance = Math.max(0.0, Math.min(100.0, textRelevance));

        // 2. Deal Score (Weight: 25%) - Fallback 70.0 if insufficient data
        double deal = (dealScore != null) ? dealScore.doubleValue() : 70.0;
        deal = Math.max(0.0, Math.min(100.0, deal));

        // 3. Listing Quality Score (Weight: 15%)
        double quality = (listingQualityScore != null) ? listingQualityScore.doubleValue() : 50.0;
        quality = Math.max(0.0, Math.min(100.0, quality));

        // 4. Freshness Score (Weight: 10%)
        double freshness = calculateFreshnessScore(publishedAt);

        // 5. Seller Trust Score (Weight: 10%)
        double trust = calculateSellerTrustScore(sellerType, dealerVerificationLevel);

        double compositeScore = (0.40 * relevance)
            + (0.25 * deal)
            + (0.15 * quality)
            + (0.10 * freshness)
            + (0.10 * trust);

        return Math.round(compositeScore * 100.0) / 100.0;
    }

    private double calculateFreshnessScore(Instant publishedAt) {
        if (publishedAt == null) return 50.0;
        long days = Duration.between(publishedAt, Instant.now()).toDays();
        if (days <= 3) return 100.0;
        if (days <= 7) return 85.0;
        if (days <= 14) return 70.0;
        if (days <= 30) return 50.0;
        return 30.0;
    }

    private double calculateSellerTrustScore(SellerType sellerType, DealerVerificationLevel level) {
        if (sellerType == SellerType.CERTIFIED_DEALER || level == DealerVerificationLevel.CERTIFIED_PARTNER) {
            return 100.0;
        }
        if (sellerType == SellerType.DEALER || level == DealerVerificationLevel.BASIC_VERIFIED) {
            return 85.0;
        }
        return 65.0;
    }

    public String getVersion() {
        return AlgorithmVersion.MARKETPLACE_RANKING_V1;
    }
}
