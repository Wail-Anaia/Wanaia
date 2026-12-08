package com.wanaia.domain.garage.repository;

import com.wanaia.domain.garage.model.ExpenseType;
import com.wanaia.domain.garage.model.VehicleExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface VehicleExpenseRepository extends JpaRepository<VehicleExpense, Long> {
    List<VehicleExpense> findByGarageVehicleIdOrderByExpenseDateDesc(Long garageVehicleId);
    List<VehicleExpense> findByGarageVehicleIdAndExpenseType(Long garageVehicleId, ExpenseType expenseType);
    List<VehicleExpense> findByGarageVehicleIdAndExpenseDateBetween(Long garageVehicleId, LocalDate startDate, LocalDate endDate);
}
