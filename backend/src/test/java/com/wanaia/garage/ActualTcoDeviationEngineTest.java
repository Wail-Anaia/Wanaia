package com.wanaia.garage;

import com.wanaia.domain.garage.dto.ActualTcoReportDto;
import com.wanaia.domain.garage.engine.ActualTcoDeviationEngineV1;
import com.wanaia.domain.garage.model.ExpenseSource;
import com.wanaia.domain.garage.model.ExpenseType;
import com.wanaia.domain.garage.model.GarageVehicle;
import com.wanaia.domain.garage.model.VehicleExpense;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ActualTcoDeviationEngineTest {

    private final ActualTcoDeviationEngineV1 engine = new ActualTcoDeviationEngineV1();

    @Test
    @DisplayName("Should calculate actual TCO and deviation when complete expense data is available")
    void shouldCalculateActualTcoWithCompleteData() {
        GarageVehicle vehicle = new GarageVehicle();
        vehicle.setId(1L);
        vehicle.setCustomNickname("RAV4 Hybride");
        vehicle.setPurchaseDate(LocalDate.now().minusMonths(12));
        vehicle.setPurchaseMileageKm(0);
        vehicle.setCurrentMileageKm(15000);

        VehicleExpense exp1 = createExpense(1L, ExpenseType.FUEL, BigDecimal.valueOf(12000.00), LocalDate.now().minusMonths(6));
        VehicleExpense exp2 = createExpense(1L, ExpenseType.MAINTENANCE, BigDecimal.valueOf(3500.00), LocalDate.now().minusMonths(4));
        VehicleExpense exp3 = createExpense(1L, ExpenseType.INSURANCE, BigDecimal.valueOf(8000.00), LocalDate.now().minusMonths(11));
        VehicleExpense exp4 = createExpense(1L, ExpenseType.TAX, BigDecimal.valueOf(1500.00), LocalDate.now().minusMonths(10));

        BigDecimal theoreticalMonthly = BigDecimal.valueOf(3000.00);

        ActualTcoReportDto result = engine.calculateActualTco(vehicle, List.of(exp1, exp2, exp3, exp4), theoreticalMonthly);

        assertNotNull(result);
        assertEquals("TCO_ACTUAL_V1", result.algorithmVersion());
        assertEquals("COMPLETE", result.dataCoverageQuality());
        assertEquals(12, result.ownershipMonths());
        assertEquals(BigDecimal.valueOf(25000.00).setScale(2), result.totalActualExpenses());
        // Actual monthly = 25000 / 12 = ~2083.33 => below expected theoretical 3000.00
        assertEquals("BELOW_EXPECTED", result.deviationEvaluation());
        assertTrue(result.deviationPct().compareTo(BigDecimal.ZERO) < 0);
    }

    @Test
    @DisplayName("Should report INSUFFICIENT coverage when only one expense category is logged")
    void shouldHandleInsufficientDataGracefully() {
        GarageVehicle vehicle = new GarageVehicle();
        vehicle.setId(2L);
        vehicle.setPurchaseDate(LocalDate.now().minusMonths(3));
        vehicle.setCurrentMileageKm(5000);

        VehicleExpense exp1 = createExpense(2L, ExpenseType.FUEL, BigDecimal.valueOf(650.00), LocalDate.now().minusMonths(1));

        ActualTcoReportDto result = engine.calculateActualTco(vehicle, List.of(exp1), BigDecimal.valueOf(2500.00));

        assertNotNull(result);
        assertEquals("INSUFFICIENT", result.dataCoverageQuality());
        assertEquals("INSUFFICIENT_DATA", result.deviationEvaluation());
    }

    @Test
    @DisplayName("Should explicitly report THEORETICAL_TCO_UNAVAILABLE without substituting hardcoded baselines")
    void shouldHandleUnavailableTheoreticalTcoWithoutHardcodedFallback() {
        GarageVehicle vehicle = new GarageVehicle();
        vehicle.setId(3L);
        vehicle.setPurchaseDate(LocalDate.now().minusMonths(12));
        vehicle.setPurchaseMileageKm(0);
        vehicle.setCurrentMileageKm(15000);

        VehicleExpense exp1 = createExpense(3L, ExpenseType.FUEL, BigDecimal.valueOf(8000.00), LocalDate.now().minusMonths(6));
        VehicleExpense exp2 = createExpense(3L, ExpenseType.MAINTENANCE, BigDecimal.valueOf(2000.00), LocalDate.now().minusMonths(4));
        VehicleExpense exp3 = createExpense(3L, ExpenseType.INSURANCE, BigDecimal.valueOf(5000.00), LocalDate.now().minusMonths(10));
        VehicleExpense exp4 = createExpense(3L, ExpenseType.TAX, BigDecimal.valueOf(1500.00), LocalDate.now().minusMonths(9));

        ActualTcoReportDto result = engine.calculateActualTco(vehicle, List.of(exp1, exp2, exp3, exp4), (BigDecimal) null);

        assertNotNull(result);
        assertNull(result.theoreticalMonthlyTco());
        assertNull(result.theoreticalCostPerKm());
        assertNull(result.deviationPct());
        assertEquals("THEORETICAL_TCO_UNAVAILABLE", result.deviationEvaluation());
        assertEquals("COMPLETE", result.dataCoverageQuality());
        assertNotNull(result.totalActualExpenses());
    }

    private VehicleExpense createExpense(Long vehicleId, ExpenseType type, BigDecimal amount, LocalDate date) {
        VehicleExpense e = new VehicleExpense();
        e.setGarageVehicleId(vehicleId);
        e.setExpenseType(type);
        e.setExpenseSource(ExpenseSource.USER_ENTERED);
        e.setAmount(amount);
        e.setExpenseDate(date);
        return e;
    }
}
