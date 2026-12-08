package com.wanaia.domain.garage.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public record ActualTcoReportDto(
    String algorithmVersion,
    String theoreticalAlgorithmVersion,
    String theoreticalSnapshotHash,
    Long garageVehicleId,
    String vehicleNickname,
    Integer ownershipMonths,
    Integer totalMileageDrivenKm,
    BigDecimal totalActualExpenses,
    BigDecimal actualMonthlyAverage,
    BigDecimal actualCostPerKm,
    BigDecimal theoreticalMonthlyTco,
    BigDecimal theoreticalCostPerKm,
    BigDecimal deviationPct,
    String deviationEvaluation, // BELOW_EXPECTED, AS_EXPECTED, HIGHER_THAN_EXPECTED, INSUFFICIENT_DATA, THEORETICAL_TCO_UNAVAILABLE
    String dataCoverageQuality, // COMPLETE, PARTIAL, INSUFFICIENT
    Map<String, BigDecimal> expensesByCategory,
    Map<String, Object> assumptions,
    Instant calculatedAt
) {}
