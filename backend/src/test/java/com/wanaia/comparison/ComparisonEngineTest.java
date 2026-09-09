package com.wanaia.comparison;

import com.wanaia.domain.comparison.dto.ComparedProductDto;
import com.wanaia.domain.comparison.dto.DimensionComparisonDto;
import com.wanaia.domain.comparison.engine.ComparisonEngineV1;
import com.wanaia.domain.decision.model.GlobalScoreOutput;
import com.wanaia.domain.decision.model.TcoOutput;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ComparisonEngineTest {

    private ComparisonEngineV1 comparisonEngine;

    @BeforeEach
    void setUp() {
        comparisonEngine = new ComparisonEngineV1();
    }

    @Test
    @DisplayName("Comparison Engine must compute dimension deltas and correctly identify metric winners")
    void shouldComputeDimensionDeltasAndIdentifyWinners() {
        GlobalScoreOutput score1 = new GlobalScoreOutput(1L, "V1", BigDecimal.valueOf(82.0), "GOOD", BigDecimal.valueOf(1.0), Collections.emptyMap(), Collections.emptyList(), "", "");
        GlobalScoreOutput score2 = new GlobalScoreOutput(2L, "V1", BigDecimal.valueOf(78.0), "GOOD", BigDecimal.valueOf(1.0), Collections.emptyMap(), Collections.emptyList(), "", "");

        TcoOutput.TcoHorizonBreakdown tco1 = new TcoOutput.TcoHorizonBreakdown(5, BigDecimal.valueOf(415000), BigDecimal.valueOf(6916), BigDecimal.valueOf(0.55), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        TcoOutput.TcoHorizonBreakdown tco2 = new TcoOutput.TcoHorizonBreakdown(5, BigDecimal.valueOf(445000), BigDecimal.valueOf(7416), BigDecimal.valueOf(0.59), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        ComparedProductDto p1 = new ComparedProductDto(
            1L, "Toyota", "RAV4", "Hybrid AWD-i", "CAR", "SUV", 2023,
            BigDecimal.valueOf(415000), "MAD", "HEV", "AUTOMATIC", 222, 221,
            8.1, 5.7, null, 5, 580, 5.0, score1, null, tco1, Collections.emptyList(), Collections.emptyList()
        );

        ComparedProductDto p2 = new ComparedProductDto(
            2L, "Peugeot", "3008", "Allure Hybrid 136", "CAR", "SUV", 2024,
            BigDecimal.valueOf(340000), "MAD", "MHEV", "AUTOMATIC", 136, 230,
            10.2, 5.5, null, 5, 520, 5.0, score2, null, tco2, Collections.emptyList(), Collections.emptyList()
        );

        List<DimensionComparisonDto> deltas = comparisonEngine.computeDimensionDeltas(List.of(p1, p2));

        assertNotNull(deltas);
        assertFalse(deltas.isEmpty());

        // Performance dimension: RAV4 has 222 hp vs 3008 136 hp -> Winner should be Product 1
        DimensionComparisonDto perfDim = deltas.stream().filter(d -> "PERFORMANCE".equals(d.dimensionKey())).findFirst().orElseThrow();
        var powerMetric = perfDim.metrics().stream().filter(m -> "POWER_HP".equals(m.metricKey())).findFirst().orElseThrow();
        assertEquals(1L, powerMetric.winnerProductId(), "Toyota RAV4 should win power metric");

        // Financial dimension: Peugeot 3008 has lower MSRP (340k vs 415k) -> Winner should be Product 2
        DimensionComparisonDto finDim = deltas.stream().filter(d -> "FINANCIALS".equals(d.dimensionKey())).findFirst().orElseThrow();
        var priceMetric = finDim.metrics().stream().filter(m -> "PURCHASE_PRICE".equals(m.metricKey())).findFirst().orElseThrow();
        assertEquals(2L, priceMetric.winnerProductId(), "Peugeot 3008 should win purchase price metric (lower is better)");

        // Overall Verdict
        String verdict = comparisonEngine.generateOverallVerdict(List.of(p1, p2));
        assertNotNull(verdict);
        assertTrue(verdict.contains("Toyota RAV4") || verdict.contains("Peugeot 3008"));
    }
}
