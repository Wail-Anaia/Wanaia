package com.wanaia.domain.garage.dto;

import com.wanaia.domain.garage.model.ExpenseSource;
import com.wanaia.domain.garage.model.ExpenseType;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record LogExpenseRequest(
    @NotNull ExpenseType expenseType,
    ExpenseSource expenseSource,
    @NotNull LocalDate expenseDate,
    @NotNull BigDecimal amount,
    String currencyCode,
    Integer odometerKm,
    BigDecimal energyQuantity,
    BigDecimal unitPrice,
    String serviceProvider,
    String notes,
    Long receiptDocumentId
) {}
