package com.wanaia.domain.garage.dto;

import com.wanaia.domain.garage.model.OwnershipStatus;
import java.math.BigDecimal;

public record UpdateGarageVehicleRequest(
    String customNickname,
    String licensePlateMasked,
    Integer currentMileageKm,
    OwnershipStatus ownershipStatus,
    Boolean isPrimaryVehicle,
    BigDecimal purchasePrice
) {}
