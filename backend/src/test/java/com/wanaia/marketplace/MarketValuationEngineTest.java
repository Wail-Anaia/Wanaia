package com.wanaia.marketplace;

import com.wanaia.domain.marketplace.dto.MarketValuationReportDto;
import com.wanaia.domain.marketplace.dto.MarketValuationRequest;
import com.wanaia.domain.marketplace.engine.MarketValuationEngineV1;
import com.wanaia.domain.marketplace.model.VehicleCondition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MarketValuationEngineTest {

    private final MarketValuationEngineV1 engine = new MarketValuationEngineV1();

    @Test
    @DisplayName("Should calculate fair valuation with sufficient market data and GREAT_DEAL rating")
    void shouldCalculateValuationWithSufficientData() {
        MarketValuationRequest request = new MarketValuationRequest(
            1L,
            2023,
            25000,
            VehicleCondition.CERTIFIED_PRE_OWNED,
            "MAR",
            BigDecimal.valueOf(295000.00) // Asking price below market gives GREAT_DEAL
        );

        BigDecimal msrp = BigDecimal.valueOf(415000.00);
        List<BigDecimal> observedPrices = List.of(
            BigDecimal.valueOf(340000.00),
            BigDecimal.valueOf(355000.00),
            BigDecimal.valueOf(360000.00),
            BigDecimal.valueOf(365000.00),
            BigDecimal.valueOf(370000.00)
        );

        MarketValuationReportDto result = engine.calculateValuation(request, msrp, "Toyota RAV4 Dynamic+ AWD", observedPrices);

        assertNotNull(result);
        assertEquals("VALUATION_V1", result.algorithmVersion());
        assertEquals("SUFFICIENT", result.dataSufficiency());
        assertEquals("HIGH", result.confidenceLevel());
        assertEquals(5, result.observedSampleCount());
        assertTrue(result.estimatedFairValue().compareTo(BigDecimal.valueOf(330000)) > 0);
        assertEquals("GREAT_DEAL", result.computedDealRating());
        assertNotNull(result.computedDealScore());
        assertTrue(result.computedDealScore().compareTo(BigDecimal.valueOf(80)) >= 0);
    }

    @Test
    @DisplayName("Should return INSUFFICIENT_DATA status when comparable count N < 5")
    void shouldHandleInsufficientDataGracefully() {
        MarketValuationRequest request = new MarketValuationRequest(
            1L,
            2024,
            10000,
            VehicleCondition.USED,
            "MAR",
            BigDecimal.valueOf(380000.00)
        );

        BigDecimal msrp = BigDecimal.valueOf(415000.00);
        List<BigDecimal> observedPrices = List.of(BigDecimal.valueOf(390000.00)); // Only 1 listing

        MarketValuationReportDto result = engine.calculateValuation(request, msrp, "Toyota RAV4", observedPrices);

        assertNotNull(result);
        assertEquals("INSUFFICIENT_DATA", result.dataSufficiency());
        assertEquals(1, result.observedSampleCount());
        assertEquals("INSUFFICIENT_DATA", result.computedDealRating());
    }
}
