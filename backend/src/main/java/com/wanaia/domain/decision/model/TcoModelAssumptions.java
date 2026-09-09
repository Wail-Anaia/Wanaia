package com.wanaia.domain.decision.model;

import java.math.BigDecimal;
import java.util.Map;

public record TcoModelAssumptions(
    String version,
    Map<Integer, BigDecimal> residualValueRetentionByYear,
    BigDecimal annualRoutineMaintenanceRatePct, // e.g. 0.012 (1.2% MSRP)
    BigDecimal evMaintenanceDiscountFactor,     // e.g. 0.60 (40% lower maintenance)
    BigDecimal financedPortionPct,              // e.g. 0.70 (70% financed)
    BigDecimal financingAmortizationFactor,     // e.g. 0.55
    String methodologyNotes
) {
    public static TcoModelAssumptions v1() {
        return new TcoModelAssumptions(
            "TCO_ASSUMPTIONS_V1",
            Map.of(
                1, BigDecimal.valueOf(0.82), // 82% residual after 1 year (18% depreciation)
                3, BigDecimal.valueOf(0.65), // 65% residual after 3 years (35% depreciation)
                5, BigDecimal.valueOf(0.50)  // 50% residual after 5 years (50% depreciation)
            ),
            BigDecimal.valueOf(0.012),
            BigDecimal.valueOf(0.60),
            BigDecimal.valueOf(0.70),
            BigDecimal.valueOf(0.55),
            "Baseline empirical depreciation curves and maintenance expenditure for sovereign automotive markets."
        );
    }
}
