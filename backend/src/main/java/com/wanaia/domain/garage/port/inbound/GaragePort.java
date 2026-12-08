package com.wanaia.domain.garage.port.inbound;

import com.wanaia.domain.garage.dto.*;
import java.util.List;
import java.util.Optional;

public interface GaragePort {
    List<GarageVehicleDto> getUserGarage(Long userId);
    Optional<GarageVehicleDto> getVehicleById(Long vehicleId, Long userId);
    GarageVehicleDto addVehicle(AddGarageVehicleRequest request, Long userId);
    GarageVehicleDto updateVehicle(Long vehicleId, UpdateGarageVehicleRequest request, Long userId);
    void removeVehicle(Long vehicleId, Long userId);
    VehicleExpenseDto logExpense(Long vehicleId, LogExpenseRequest request, Long userId);
    List<VehicleExpenseDto> getVehicleExpenses(Long vehicleId, Long userId);
    ActualTcoReportDto calculateActualTco(Long vehicleId, Long userId);
    boolean isActiveOwnerOfPassport(Long userId, Long passportId);
    Optional<GarageVehicleDto> findOwnedVehicleForProduct(Long userId, Long productId, Long requestedGarageVehicleId);
}
