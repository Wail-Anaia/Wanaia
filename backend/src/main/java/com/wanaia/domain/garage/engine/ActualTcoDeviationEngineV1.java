package com.wanaia.domain.garage.engine;

import com.wanaia.domain.decision.calculator.AlgorithmVersion;
import com.wanaia.domain.decision.model.TcoOutput;
import com.wanaia.domain.garage.dto.ActualTcoReportDto;
import com.wanaia.domain.garage.model.ExpenseType;
import com.wanaia.domain.garage.model.GarageVehicle;
import com.wanaia.domain.garage.model.VehicleExpense;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
public class ActualTcoDeviationEngineV1 {

    public ActualTcoReportDto calculateActualTco(
        GarageVehicle vehicle,
        List<VehicleExpense> expenses,
        BigDecimal theoreticalMonthlyTco
    ) {
        return calculateActualTco(vehicle, expenses, theoreticalMonthlyTco, null, null, null, null);
    }

    public ActualTcoReportDto calculateActualTco(
        GarageVehicle vehicle,
        List<VehicleExpense> expenses,
        TcoOutput theoreticalTco
    ) {
        if (theoreticalTco == null || theoreticalTco.horizons() == null || theoreticalTco.horizons().isEmpty()) {
            return calculateActualTco(vehicle, expenses, null, null, null, null, null);
        }

        int months = computeOwnershipMonths(vehicle, expenses);
        int selectedHorizonYears = (months <= 12) ? 1 : (months <= 36 ? 3 : 5);
        TcoOutput.TcoHorizonBreakdown horizon = theoreticalTco.horizons().getOrDefault(
            selectedHorizonYears,
            theoreticalTco.horizons().get(3)
        );
        if (horizon == null) {
            horizon = theoreticalTco.horizons().values().iterator().next();
        }

        return calculateActualTco(
            vehicle,
            expenses,
            horizon.monthlyAverageCost(),
            horizon.costPerKm(),
            theoreticalTco.algorithmVersion(),
            theoreticalTco.snapshotHash(),
            selectedHorizonYears
        );
    }

    private ActualTcoReportDto calculateActualTco(
        GarageVehicle vehicle,
        List<VehicleExpense> expenses,
        BigDecimal theoreticalMonthlyTco,
        BigDecimal explicitTheoreticalCostPerKm,
        String theoreticalAlgorithmVersion,
        String theoreticalSnapshotHash,
        Integer theoreticalHorizonYears
    ) {
        if (vehicle == null) {
            throw new IllegalArgumentException("GarageVehicle must not be null.");
        }

        List<VehicleExpense> safeExpenses = (expenses != null) ? expenses : List.of();

        // 1. Group expenses by category (ACTUAL_TCO)
        Map<String, BigDecimal> expensesByCategory = new LinkedHashMap<>();
        BigDecimal totalExpenses = BigDecimal.ZERO;
        Set<ExpenseType> loggedTypes = new LinkedHashSet<>();

        for (VehicleExpense exp : safeExpenses) {
            if (exp.getAmount() != null && exp.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                String typeName = exp.getExpenseType().name();
                expensesByCategory.merge(typeName, exp.getAmount(), BigDecimal::add);
                totalExpenses = totalExpenses.add(exp.getAmount());
                loggedTypes.add(exp.getExpenseType());
            }
        }

        // 2. Ownership Duration in Months
        LocalDate startDate = resolveOwnershipStartDate(vehicle, safeExpenses);
        int months = computeOwnershipMonths(vehicle, safeExpenses);

        // 3. Mileage Calculation
        int startMileage = (vehicle.getPurchaseMileageKm() != null) ? vehicle.getPurchaseMileageKm() : 0;
        int currentMileage = (vehicle.getCurrentMileageKm() != null) ? vehicle.getCurrentMileageKm() : startMileage;
        int totalDrivenKm = Math.max(1, currentMileage - startMileage);

        // 4. Actual Monthly Average & Cost Per Km (ACTUAL_TCO)
        BigDecimal actualMonthly = totalExpenses.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        BigDecimal actualCostPerKm = totalExpenses.divide(BigDecimal.valueOf(totalDrivenKm), 3, RoundingMode.HALF_UP);

        // 5. Data Coverage Quality
        String dataCoverage;
        boolean hasEnergy = loggedTypes.contains(ExpenseType.FUEL) || loggedTypes.contains(ExpenseType.CHARGING);
        boolean hasMaintenance = loggedTypes.contains(ExpenseType.MAINTENANCE) || loggedTypes.contains(ExpenseType.REPAIR);
        boolean hasFixed = loggedTypes.contains(ExpenseType.INSURANCE) || loggedTypes.contains(ExpenseType.TAX);

        if (hasEnergy && hasMaintenance && hasFixed && safeExpenses.size() >= 4) {
            dataCoverage = "COMPLETE";
        } else if (loggedTypes.size() >= 2 && safeExpenses.size() >= 2) {
            dataCoverage = "PARTIAL";
        } else {
            dataCoverage = "INSUFFICIENT";
        }

        // 6. Theoretical Baseline Comparison (THEORETICAL_TCO & TCO_DEVIATION)
        boolean hasTheoreticalBaseline = theoreticalMonthlyTco != null && theoreticalMonthlyTco.compareTo(BigDecimal.ZERO) > 0;
        BigDecimal theoreticalMonthly = hasTheoreticalBaseline
            ? theoreticalMonthlyTco.setScale(2, RoundingMode.HALF_UP)
            : null;

        int expectedAnnualKm = 15000;
        BigDecimal theoreticalPerKm = null;
        if (hasTheoreticalBaseline) {
            theoreticalPerKm = (explicitTheoreticalCostPerKm != null)
                ? explicitTheoreticalCostPerKm.setScale(3, RoundingMode.HALF_UP)
                : theoreticalMonthly.multiply(BigDecimal.valueOf(12))
                    .divide(BigDecimal.valueOf(expectedAnnualKm), 3, RoundingMode.HALF_UP);
        }

        BigDecimal deviationPct = null;
        String evaluation;

        if (!hasTheoreticalBaseline) {
            evaluation = "THEORETICAL_TCO_UNAVAILABLE";
        } else if ("INSUFFICIENT".equals(dataCoverage)) {
            evaluation = "INSUFFICIENT_DATA";
        } else {
            double actualDouble = actualMonthly.doubleValue();
            double theoDouble = theoreticalMonthly.doubleValue();
            double dev = ((actualDouble - theoDouble) / theoDouble) * 100.0;
            deviationPct = BigDecimal.valueOf(dev).setScale(2, RoundingMode.HALF_UP);

            if (dev < -10.0) {
                evaluation = "BELOW_EXPECTED";
            } else if (dev <= 15.0) {
                evaluation = "AS_EXPECTED";
            } else {
                evaluation = "HIGHER_THAN_EXPECTED";
            }
        }

        Map<String, Object> assumptions = new LinkedHashMap<>();
        assumptions.put("ACTUAL_TCO", Map.of(
            "algorithmVersion", AlgorithmVersion.TCO_ACTUAL_V1,
            "ownershipStartDate", startDate.toString(),
            "ownershipMonthsCalculated", months,
            "totalDrivenKm", totalDrivenKm,
            "loggedExpenseCount", safeExpenses.size(),
            "loggedExpenseCategories", loggedTypes.stream().map(Enum::name).toList()
        ));
        assumptions.put("THEORETICAL_TCO", Map.of(
            "available", hasTheoreticalBaseline,
            "algorithmVersion", theoreticalAlgorithmVersion != null ? theoreticalAlgorithmVersion : "UNAVAILABLE",
            "snapshotHash", theoreticalSnapshotHash != null ? theoreticalSnapshotHash : "UNAVAILABLE",
            "selectedHorizonYears", theoreticalHorizonYears != null ? theoreticalHorizonYears : 0,
            "expectedAnnualKm", expectedAnnualKm
        ));
        assumptions.put("TCO_DEVIATION", Map.of(
            "status", evaluation,
            "dataCoverageQuality", dataCoverage
        ));

        return new ActualTcoReportDto(
            AlgorithmVersion.TCO_ACTUAL_V1,
            theoreticalAlgorithmVersion,
            theoreticalSnapshotHash,
            vehicle.getId(),
            vehicle.getCustomNickname() != null ? vehicle.getCustomNickname() : "My Vehicle",
            months,
            totalDrivenKm,
            totalExpenses.setScale(2, RoundingMode.HALF_UP),
            actualMonthly,
            actualCostPerKm,
            theoreticalMonthly,
            theoreticalPerKm,
            deviationPct,
            evaluation,
            dataCoverage,
            expensesByCategory,
            assumptions,
            Instant.now()
        );
    }

    private LocalDate resolveOwnershipStartDate(GarageVehicle vehicle, List<VehicleExpense> safeExpenses) {
        LocalDate startDate = vehicle.getPurchaseDate();
        if (startDate == null && !safeExpenses.isEmpty()) {
            startDate = safeExpenses.stream()
                .map(VehicleExpense::getExpenseDate)
                .min(Comparator.naturalOrder())
                .orElse(LocalDate.now().minusMonths(1));
        } else if (startDate == null) {
            startDate = LocalDate.now().minusMonths(1);
        }
        return startDate;
    }

    private int computeOwnershipMonths(GarageVehicle vehicle, List<VehicleExpense> safeExpenses) {
        LocalDate startDate = resolveOwnershipStartDate(vehicle, safeExpenses);
        long days = Math.max(30, ChronoUnit.DAYS.between(startDate, LocalDate.now()));
        return (int) Math.max(1, days / 30);
    }
}
