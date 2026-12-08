package com.wanaia.domain.garage.model;

import com.wanaia.common.base.BaseEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "vehicle_expenses")
public class VehicleExpense extends BaseEntity {

    @Column(name = "garage_vehicle_id", nullable = false)
    private Long garageVehicleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "expense_type", nullable = false, length = 50)
    private ExpenseType expenseType;

    @Enumerated(EnumType.STRING)
    @Column(name = "expense_source", nullable = false, length = 50)
    private ExpenseSource expenseSource = ExpenseSource.USER_ENTERED;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode = "MAD";

    @Column(name = "odometer_km")
    private Integer odometerKm;

    @Column(name = "energy_quantity", precision = 8, scale = 2)
    private BigDecimal energyQuantity;

    @Column(name = "unit_price", precision = 8, scale = 3)
    private BigDecimal unitPrice;

    @Column(name = "service_provider", length = 150)
    private String serviceProvider;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "receipt_document_id")
    private Long receiptDocumentId;

    public VehicleExpense() {}

    public Long getGarageVehicleId() {
        return garageVehicleId;
    }

    public void setGarageVehicleId(Long garageVehicleId) {
        this.garageVehicleId = garageVehicleId;
    }

    public ExpenseType getExpenseType() {
        return expenseType;
    }

    public void setExpenseType(ExpenseType expenseType) {
        this.expenseType = expenseType;
    }

    public ExpenseSource getExpenseSource() {
        return expenseSource;
    }

    public void setExpenseSource(ExpenseSource expenseSource) {
        this.expenseSource = expenseSource;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public Integer getOdometerKm() {
        return odometerKm;
    }

    public void setOdometerKm(Integer odometerKm) {
        this.odometerKm = odometerKm;
    }

    public BigDecimal getEnergyQuantity() {
        return energyQuantity;
    }

    public void setEnergyQuantity(BigDecimal energyQuantity) {
        this.energyQuantity = energyQuantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getServiceProvider() {
        return serviceProvider;
    }

    public void setServiceProvider(String serviceProvider) {
        this.serviceProvider = serviceProvider;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Long getReceiptDocumentId() {
        return receiptDocumentId;
    }

    public void setReceiptDocumentId(Long receiptDocumentId) {
        this.receiptDocumentId = receiptDocumentId;
    }
}
