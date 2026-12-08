package com.wanaia.domain.garage.dto;

import com.wanaia.domain.garage.model.OwnershipStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record GarageVehicleDto(
    Long id,
    UUID uuid,
    Long userId,
    Long passportId,
    Long productId,
    String customNickname,
    String licensePlateMasked,
    Integer registrationYear,
    LocalDate purchaseDate,
    BigDecimal purchasePrice,
    Integer purchaseMileageKm,
    Integer currentMileageKm,
    OwnershipStatus ownershipStatus,
    boolean isPrimaryVehicle,
    BigDecimal totalLoggedExpenses,
    int expenseRecordCount
) {}
