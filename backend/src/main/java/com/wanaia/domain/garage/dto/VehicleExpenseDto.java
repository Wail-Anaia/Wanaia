package com.wanaia.domain.garage.dto;

import com.wanaia.domain.garage.model.ExpenseSource;
import com.wanaia.domain.garage.model.ExpenseType;
import java.math.BigDecimal;
import java.time.LocalDate;

public record VehicleExpenseDto(
    Long id,
    Long garageVehicleId,
    ExpenseType expenseType,
    ExpenseSource expenseSource,
    LocalDate expenseDate,
    BigDecimal amount,
    String currencyCode,
    Integer odometerKm,
    BigDecimal energyQuantity,
    BigDecimal unitPrice,
    String serviceProvider,
    String notes,
    Long receiptDocumentId
) {}
