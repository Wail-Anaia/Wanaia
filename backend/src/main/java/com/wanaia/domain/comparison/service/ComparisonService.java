package com.wanaia.domain.comparison.service;

import com.wanaia.domain.comparison.dto.*;
import com.wanaia.domain.comparison.engine.ComparisonEngineV1;
import com.wanaia.domain.comparison.port.inbound.ComparisonPort;
import com.wanaia.domain.decision.calculator.*;
import com.wanaia.domain.decision.model.*;
import com.wanaia.domain.mobility.dto.MobilityProductDetailDto;
import com.wanaia.domain.mobility.port.inbound.MobilityProductQueryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ComparisonService implements ComparisonPort {

    private final MobilityProductQueryPort mobilityProductQueryPort;
    private final GlobalScoreCalculatorV1 globalScoreCalculator;
    private final PersonalFitScoreCalculatorV2 personalFitScoreCalculator;
    private final TcoCalculatorV1 tcoCalculator;
    private final ComparisonEngineV1 comparisonEngine;

    public ComparisonService(
        MobilityProductQueryPort mobilityProductQueryPort,
        GlobalScoreCalculatorV1 globalScoreCalculator,
        PersonalFitScoreCalculatorV2 personalFitScoreCalculator,
        TcoCalculatorV1 tcoCalculator,
        ComparisonEngineV1 comparisonEngine
    ) {
        this.mobilityProductQueryPort = mobilityProductQueryPort;
        this.globalScoreCalculator = globalScoreCalculator;
        this.personalFitScoreCalculator = personalFitScoreCalculator;
        this.tcoCalculator = tcoCalculator;
        this.comparisonEngine = comparisonEngine;
    }

    @Override
    public ProductComparisonResponse compareProducts(ComparisonRequest request) {
        if (request == null || request.productIds() == null || request.productIds().isEmpty()) {
            throw new IllegalArgumentException("At least 2 product IDs are required for comparison.");
        }

        if (request.productIds().size() > 4) {
            throw new IllegalArgumentException("Comparison supports a maximum of 4 products simultaneously.");
        }

        String marketCode = (request.marketCode() != null) ? request.marketCode() : "MA";
        MarketContext marketContext = "FR".equalsIgnoreCase(marketCode) ? MarketContext.france() : MarketContext.morocco();

        List<ComparedProductDto> comparedProducts = new ArrayList<>();

        for (Long productId : request.productIds()) {
            MobilityProductDetailDto detail = mobilityProductQueryPort.getProductDetailById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Mobility Product with ID " + productId + " not found."));

            BigDecimal price = (detail.safetyRatingNcap() != null)
                ? BigDecimal.valueOf(300000.00)
                : BigDecimal.valueOf(250000.00);

            Double consumption = (detail.powertrain() != null && detail.powertrain().wltpConsumptionMetric() != null)
                ? detail.powertrain().wltpConsumptionMetric().doubleValue()
                : 6.0;

            Double accel = (detail.powertrain() != null && detail.powertrain().acceleration0100S() != null)
                ? detail.powertrain().acceleration0100S().doubleValue()
                : 9.5;

            // 1. Calculate Global Score
            GlobalScoreInput globalIn = new GlobalScoreInput(
                detail.id(),
                detail.variantName(),
                detail.bodyStyle(),
                (detail.powertrain() != null) ? detail.powertrain().propulsionType() : "ICE",
                price,
                detail.safetyRatingNcap() != null ? detail.safetyRatingNcap().doubleValue() : null,
                80.0,
                consumption,
                detail.powertrain() != null ? detail.powertrain().combinedPowerHp() : 120,
                accel,
                detail.bootCapacityLiters(),
                detail.seatCount(),
                0.65,
                Collections.emptyMap()
            );
            GlobalScoreOutput globalOut = globalScoreCalculator.calculate(globalIn);

            // 2. Calculate Personal Fit Score (if profile provided)
            PersonalFitScoreOutput fitOut = null;
            if (request.userProfile() != null) {
                PersonalFitScoreInput fitIn = new PersonalFitScoreInput(
                    detail.id(),
                    detail.variantName(),
                    detail.bodyStyle(),
                    (detail.powertrain() != null) ? detail.powertrain().propulsionType() : "ICE",
                    price,
                    consumption,
                    detail.seatCount(),
                    2,
                    detail.bootCapacityLiters(),
                    80.0,
                    accel,
                    request.userProfile()
                );
                fitOut = personalFitScoreCalculator.calculate(fitIn);
            }

            // 3. Calculate 5-Year TCO
            TcoInput tcoIn = new TcoInput(
                detail.id(),
                price,
                15000,
                consumption,
                (detail.powertrain() != null) ? detail.powertrain().propulsionType() : "ICE",
                8,
                BigDecimal.valueOf(1500.00),
                marketContext
            );
            TcoOutput tcoOut = tcoCalculator.calculate(tcoIn);
            TcoOutput.TcoHorizonBreakdown fiveYear = tcoOut.horizons().get(5);

            List<String> keyStrengths = new ArrayList<>();
            List<String> keyTradeOffs = new ArrayList<>();
            for (ScoreExplanationItem item : globalOut.explanations()) {
                if (item.getType() == ExplanationType.PRO) keyStrengths.add(item.getMessageTemplate());
                if (item.getType() == ExplanationType.CON) keyTradeOffs.add(item.getMessageTemplate());
            }

            comparedProducts.add(new ComparedProductDto(
                detail.id(),
                detail.brandName(),
                detail.modelName(),
                detail.variantName(),
                (detail.generationName() != null) ? "CAR" : "VEHICLE",
                detail.bodyStyle(),
                2024,
                price,
                marketContext.currencyCode(),
                (detail.powertrain() != null) ? detail.powertrain().propulsionType() : "ICE",
                (detail.powertrain() != null) ? detail.powertrain().driveLayout() : "FWD",
                (detail.powertrain() != null) ? detail.powertrain().combinedPowerHp() : null,
                (detail.powertrain() != null) ? detail.powertrain().combinedTorqueNm() : null,
                accel,
                consumption,
                (detail.powertrain() != null && detail.powertrain().evRangeWltpKm() != null) ? detail.powertrain().evRangeWltpKm().doubleValue() : null,
                detail.seatCount(),
                detail.bootCapacityLiters(),
                (detail.safetyRatingNcap() != null) ? detail.safetyRatingNcap().doubleValue() : null,
                globalOut,
                fitOut,
                fiveYear,
                keyStrengths,
                keyTradeOffs
            ));
        }

        List<DimensionComparisonDto> dimensions = comparisonEngine.computeDimensionDeltas(comparedProducts);
        String overallVerdict = comparisonEngine.generateOverallVerdict(comparedProducts);

        return new ProductComparisonResponse(
            ComparisonEngineV1.VERSION,
            marketCode,
            comparedProducts,
            dimensions,
            overallVerdict
        );
    }
}
