package com.wanaia.domain.search.ranking;

import com.wanaia.domain.decision.calculator.AlgorithmVersion;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class SearchRankingAlgorithmV1 {

    public static final String VERSION = AlgorithmVersion.SEARCH_RANKING_V1;

    public double calculateRankScore(
        double textRelevanceScore, // 0.0 to 100.0
        Double wanaiaGlobalScore,  // 0.0 to 100.0
        BigDecimal price,
        String sortBy
    ) {
        if ("WANAIA_SCORE".equalsIgnoreCase(sortBy)) {
            return (wanaiaGlobalScore != null) ? wanaiaGlobalScore : 50.0;
        }

        if ("PRICE_ASC".equalsIgnoreCase(sortBy)) {
            return (price != null) ? 1_000_000_000.0 - price.doubleValue() : 0.0;
        }

        if ("PRICE_DESC".equalsIgnoreCase(sortBy)) {
            return (price != null) ? price.doubleValue() : 0.0;
        }

        // Default: RELEVANCE + WANAIA Intelligence Quality Boost
        double wanaiaComponent = (wanaiaGlobalScore != null) ? wanaiaGlobalScore : 65.0;

        // Weights: 70% Text Relevance + 30% WANAIA Global Score
        double composite = (textRelevanceScore * 0.70) + (wanaiaComponent * 0.30);
        return BigDecimal.valueOf(composite).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
