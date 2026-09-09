package com.wanaia.search;

import com.wanaia.domain.search.ranking.SearchRankingAlgorithmV1;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class SearchRankingAlgorithmTest {

    private SearchRankingAlgorithmV1 rankingAlgorithm;

    @BeforeEach
    void setUp() {
        rankingAlgorithm = new SearchRankingAlgorithmV1();
    }

    @Test
    @DisplayName("Exact text match with high WANAIA Score must produce top ranking score")
    void shouldCalculateTopRankForExactMatch() {
        double score = rankingAlgorithm.calculateRankScore(100.0, 85.0, BigDecimal.valueOf(350000.00), "RELEVANCE");
        // 100 * 0.70 + 85 * 0.30 = 70 + 25.5 = 95.5
        assertEquals(95.5, score, 0.01);
    }

    @Test
    @DisplayName("Deterministic: Same inputs must produce exact same rank score")
    void shouldProduceDeterministicRankScore() {
        double score1 = rankingAlgorithm.calculateRankScore(80.0, 75.0, BigDecimal.valueOf(250000.00), "RELEVANCE");
        double score2 = rankingAlgorithm.calculateRankScore(80.0, 75.0, BigDecimal.valueOf(250000.00), "RELEVANCE");
        assertEquals(score1, score2);
    }
}
