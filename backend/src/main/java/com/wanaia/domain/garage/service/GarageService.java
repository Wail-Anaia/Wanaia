package com.wanaia.domain.garage.service;

import com.wanaia.common.exception.ResourceNotFoundException;
import com.wanaia.domain.decision.model.TcoOutput;
import com.wanaia.domain.decision.port.inbound.DecisionEnginePort;
import com.wanaia.domain.garage.dto.*;
import com.wanaia.domain.garage.engine.ActualTcoDeviationEngineV1;
import com.wanaia.domain.garage.model.*;
import com.wanaia.domain.garage.port.inbound.GaragePort;
import com.wanaia.domain.garage.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class GarageService implements GaragePort {

    private final GarageVehicleRepository garageRepository;
    private final VehicleExpenseRepository expenseRepository;
    private final ActualTcoDeviationEngineV1 tcoDeviationEngine;
    private final DecisionEnginePort decisionEnginePort;

    public GarageService(
        GarageVehicleRepository garageRepository,
        VehicleExpenseRepository expenseRepository,
        ActualTcoDeviationEngineV1 tcoDeviationEngine,
        DecisionEnginePort decisionEnginePort
    ) {
        this.garageRepository = garageRepository;
        this.expenseRepository = expenseRepository;
        this.tcoDeviationEngine = tcoDeviationEngine;
        this.decisionEnginePort = decisionEnginePort;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GarageVehicleDto> getUserGarage(Long userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to view garage.");
        }
        return garageRepository.findByUserId(userId).stream()
            .map(this::toVehicleDto)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GarageVehicleDto> getVehicleById(Long vehicleId, Long userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to view garage vehicle.");
        }
        return garageRepository.findById(vehicleId)
            .map(vehicle -> {
                if (!vehicle.getUserId().equals(userId)) {
                    throw new AccessDeniedException("Unauthorized to access this garage vehicle.");
                }
                return toVehicleDto(vehicle);
            });
    }

    @Override
    public GarageVehicleDto addVehicle(AddGarageVehicleRequest request, Long userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to add garage vehicle.");
        }

        GarageVehicle vehicle = new GarageVehicle();
        vehicle.setUserId(userId);
        vehicle.setPassportId(request.passportId());
        vehicle.setProductId(request.productId());
        vehicle.setCustomNickname(request.customNickname());
        vehicle.setLicensePlateMasked(request.licensePlateMasked());
        vehicle.setRegistrationYear(request.registrationYear());
        vehicle.setPurchaseDate(request.purchaseDate());
        vehicle.setPurchasePrice(request.purchasePrice());
        vehicle.setPurchaseMileageKm(request.purchaseMileageKm());
        vehicle.setCurrentMileageKm(request.currentMileageKm());
        vehicle.setOwnershipStatus((request.ownershipStatus() != null) ? request.ownershipStatus() : OwnershipStatus.OWNED);
        vehicle.setPrimaryVehicle(Boolean.TRUE.equals(request.isPrimaryVehicle()));

        GarageVehicle saved = garageRepository.save(vehicle);
        return toVehicleDto(saved);
    }

    @Override
    public GarageVehicleDto updateVehicle(Long vehicleId, UpdateGarageVehicleRequest request, Long userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to update garage vehicle.");
        }

        GarageVehicle vehicle = garageRepository.findById(vehicleId)
            .orElseThrow(() -> new ResourceNotFoundException("GarageVehicle", "id", vehicleId));

        if (!vehicle.getUserId().equals(userId)) {
            throw new AccessDeniedException("Unauthorized to update another user's garage vehicle.");
        }

        if (request.customNickname() != null) vehicle.setCustomNickname(request.customNickname());
        if (request.licensePlateMasked() != null) vehicle.setLicensePlateMasked(request.licensePlateMasked());
        if (request.currentMileageKm() != null) vehicle.setCurrentMileageKm(request.currentMileageKm());
        if (request.ownershipStatus() != null) vehicle.setOwnershipStatus(request.ownershipStatus());
        if (request.isPrimaryVehicle() != null) vehicle.setPrimaryVehicle(request.isPrimaryVehicle());
        if (request.purchasePrice() != null) vehicle.setPurchasePrice(request.purchasePrice());

        GarageVehicle updated = garageRepository.save(vehicle);
        return toVehicleDto(updated);
    }

    @Override
    public void removeVehicle(Long vehicleId, Long userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to delete garage vehicle.");
        }

        GarageVehicle vehicle = garageRepository.findById(vehicleId)
            .orElseThrow(() -> new ResourceNotFoundException("GarageVehicle", "id", vehicleId));

        if (!vehicle.getUserId().equals(userId)) {
            throw new AccessDeniedException("Unauthorized to delete another user's garage vehicle.");
        }

        garageRepository.delete(vehicle);
    }

    @Override
    public VehicleExpenseDto logExpense(Long vehicleId, LogExpenseRequest request, Long userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to log expenses.");
        }

        GarageVehicle vehicle = garageRepository.findById(vehicleId)
            .orElseThrow(() -> new ResourceNotFoundException("GarageVehicle", "id", vehicleId));

        if (!vehicle.getUserId().equals(userId)) {
            throw new AccessDeniedException("Unauthorized to log expenses for another user's vehicle.");
        }

        VehicleExpense exp = new VehicleExpense();
        exp.setGarageVehicleId(vehicle.getId());
        exp.setExpenseType(request.expenseType());
        exp.setExpenseSource((request.expenseSource() != null) ? request.expenseSource() : ExpenseSource.USER_ENTERED);
        exp.setExpenseDate(request.expenseDate());
        exp.setAmount(request.amount());
        exp.setCurrencyCode((request.currencyCode() != null) ? request.currencyCode() : "MAD");
        exp.setOdometerKm(request.odometerKm());
        exp.setEnergyQuantity(request.energyQuantity());
        exp.setUnitPrice(request.unitPrice());
        exp.setServiceProvider(request.serviceProvider());
        exp.setNotes(request.notes());
        exp.setReceiptDocumentId(request.receiptDocumentId());

        // Update vehicle odometer if higher
        if (request.odometerKm() != null && request.odometerKm() > vehicle.getCurrentMileageKm()) {
            vehicle.setCurrentMileageKm(request.odometerKm());
            garageRepository.save(vehicle);
        }

        VehicleExpense saved = expenseRepository.save(exp);
        return toExpenseDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VehicleExpenseDto> getVehicleExpenses(Long vehicleId, Long userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to view vehicle expenses.");
        }

        GarageVehicle vehicle = garageRepository.findById(vehicleId)
            .orElseThrow(() -> new ResourceNotFoundException("GarageVehicle", "id", vehicleId));

        if (!vehicle.getUserId().equals(userId)) {
            throw new AccessDeniedException("Unauthorized to view expenses for another user's vehicle.");
        }

        return expenseRepository.findByGarageVehicleIdOrderByExpenseDateDesc(vehicleId).stream()
            .map(this::toExpenseDto)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ActualTcoReportDto calculateActualTco(Long vehicleId, Long userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to calculate actual TCO.");
        }

        GarageVehicle vehicle = garageRepository.findById(vehicleId)
            .orElseThrow(() -> new ResourceNotFoundException("GarageVehicle", "id", vehicleId));

        if (!vehicle.getUserId().equals(userId)) {
            throw new AccessDeniedException("Unauthorized to calculate TCO for another user's vehicle.");
        }

        List<VehicleExpense> expenses = expenseRepository.findByGarageVehicleIdOrderByExpenseDateDesc(vehicleId);
        TcoOutput theoreticalTco = null;
        if (vehicle.getProductId() != null) {
            try {
                theoreticalTco = decisionEnginePort.calculateTco(vehicle.getProductId(), "MAR");
            } catch (ResourceNotFoundException ignored) {
                theoreticalTco = null;
            }
        }
        return tcoDeviationEngine.calculateActualTco(vehicle, expenses, theoreticalTco);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActiveOwnerOfPassport(Long userId, Long passportId) {
        if (userId == null || passportId == null) {
            return false;
        }
        return garageRepository.existsByUserIdAndPassportIdAndOwnershipStatusIn(
            userId,
            passportId,
            List.of(OwnershipStatus.OWNED, OwnershipStatus.LEASED)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GarageVehicleDto> findOwnedVehicleForProduct(Long userId, Long productId, Long requestedGarageVehicleId) {
        if (userId == null || productId == null) {
            return Optional.empty();
        }
        if (requestedGarageVehicleId != null) {
            return garageRepository.findByIdAndUserId(requestedGarageVehicleId, userId)
                .filter(v -> productId.equals(v.getProductId()))
                .filter(v -> v.getOwnershipStatus() == OwnershipStatus.OWNED
                    || v.getOwnershipStatus() == OwnershipStatus.LEASED
                    || v.getOwnershipStatus() == OwnershipStatus.SOLD)
                .map(this::toVehicleDto);
        }
        return garageRepository.findByUserId(userId).stream()
            .filter(v -> productId.equals(v.getProductId()))
            .filter(v -> v.getOwnershipStatus() == OwnershipStatus.OWNED
                || v.getOwnershipStatus() == OwnershipStatus.LEASED
                || v.getOwnershipStatus() == OwnershipStatus.SOLD)
            .findFirst()
            .map(this::toVehicleDto);
    }

    private GarageVehicleDto toVehicleDto(GarageVehicle v) {
        List<VehicleExpense> expenses = expenseRepository.findByGarageVehicleIdOrderByExpenseDateDesc(v.getId());
        BigDecimal totalExpenses = expenses.stream()
            .map(VehicleExpense::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new GarageVehicleDto(
            v.getId(),
            v.getUuid(),
            v.getUserId(),
            v.getPassportId(),
            v.getProductId(),
            v.getCustomNickname(),
            v.getLicensePlateMasked(),
            v.getRegistrationYear(),
            v.getPurchaseDate(),
            v.getPurchasePrice(),
            v.getPurchaseMileageKm(),
            v.getCurrentMileageKm(),
            v.getOwnershipStatus(),
            v.isPrimaryVehicle(),
            totalExpenses,
            expenses.size()
        );
    }

    private VehicleExpenseDto toExpenseDto(VehicleExpense e) {
        return new VehicleExpenseDto(
            e.getId(),
            e.getGarageVehicleId(),
            e.getExpenseType(),
            e.getExpenseSource(),
            e.getExpenseDate(),
            e.getAmount(),
            e.getCurrencyCode(),
            e.getOdometerKm(),
            e.getEnergyQuantity(),
            e.getUnitPrice(),
            e.getServiceProvider(),
            e.getNotes(),
            e.getReceiptDocumentId()
        );
    }
}
