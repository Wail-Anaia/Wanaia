package com.wanaia.marketplace;

import com.wanaia.domain.marketplace.engine.MarketplaceRankingAlgorithmV1;
import com.wanaia.domain.marketplace.model.DealerVerificationLevel;
import com.wanaia.domain.marketplace.model.SellerType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

class MarketplaceRankingAlgorithmTest {

    private final MarketplaceRankingAlgorithmV1 algorithm = new MarketplaceRankingAlgorithmV1();

    @Test
    @DisplayName("Should rank fresh, high-quality, certified dealer great deals higher than stale unverified listings")
    void shouldRankHighQualityCertifiedListingHigher() {
        // High quality listing
        double scoreA = algorithm.calculateRankingScore(
            90.0, // Text relevance
            BigDecimal.valueOf(90.0), // Deal Score
            BigDecimal.valueOf(95.0), // Quality Score
            Instant.now().minus(1, ChronoUnit.DAYS), // Fresh
            SellerType.CERTIFIED_DEALER,
            DealerVerificationLevel.CERTIFIED_PARTNER
        );

        // Stale, low quality listing
        double scoreB = algorithm.calculateRankingScore(
            70.0, // Text relevance
            BigDecimal.valueOf(60.0), // Deal Score
            BigDecimal.valueOf(40.0), // Quality Score
            Instant.now().minus(45, ChronoUnit.DAYS), // Stale
            SellerType.PRIVATE_SELLER,
            DealerVerificationLevel.UNVERIFIED
        );

        assertTrue(scoreA > scoreB, "Certified, fresh, high-quality listing should rank significantly higher");
        assertEquals("MARKETPLACE_RANKING_V1", algorithm.getVersion());
    }
}
