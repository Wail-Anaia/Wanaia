package com.wanaia.domain.garage.dto;

import com.wanaia.domain.garage.model.OwnershipStatus;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AddGarageVehicleRequest(
    Long passportId,
    @NotNull Long productId,
    String customNickname,
    String licensePlateMasked,
    @NotNull Integer registrationYear,
    LocalDate purchaseDate,
    BigDecimal purchasePrice,
    Integer purchaseMileageKm,
    @NotNull Integer currentMileageKm,
    OwnershipStatus ownershipStatus,
    Boolean isPrimaryVehicle
) {}
