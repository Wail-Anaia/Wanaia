package com.wanaia.domain.garage.controller;

import com.wanaia.common.api.ApiResponse;
import com.wanaia.domain.garage.dto.*;
import com.wanaia.domain.garage.port.inbound.GaragePort;
import com.wanaia.domain.user.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/garage/vehicles")
@Tag(name = "My Garage", description = "Endpoints for digital garage management, expense tracking, and actual TCO calculation")
public class GarageController {

    private final GaragePort garagePort;

    public GarageController(GaragePort garagePort) {
        this.garagePort = garagePort;
    }

    @GetMapping
    @Operation(summary = "List vehicles in current user's digital garage")
    public ResponseEntity<ApiResponse<List<GarageVehicleDto>>> getUserGarage(@AuthenticationPrincipal UserPrincipal principal) {
        Long userId = (principal != null) ? principal.getId() : null;
        List<GarageVehicleDto> vehicles = garagePort.getUserGarage(userId);
        return ResponseEntity.ok(ApiResponse.success(vehicles));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get garage vehicle details by ID")
    public ResponseEntity<ApiResponse<GarageVehicleDto>> getVehicleById(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        return garagePort.getVehicleById(id, userId)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Add an owned or leased vehicle to the user's digital garage")
    public ResponseEntity<ApiResponse<GarageVehicleDto>> addVehicle(
        @Valid @RequestBody AddGarageVehicleRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        GarageVehicleDto created = garagePort.addVehicle(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update garage vehicle attributes")
    public ResponseEntity<ApiResponse<GarageVehicleDto>> updateVehicle(
        @PathVariable Long id,
        @Valid @RequestBody UpdateGarageVehicleRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        GarageVehicleDto updated = garagePort.updateVehicle(id, request, userId);
        return ResponseEntity.ok(ApiResponse.success(updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove a vehicle from digital garage")
    public ResponseEntity<ApiResponse<Void>> removeVehicle(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        garagePort.removeVehicle(id, userId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/{id}/expenses")
    @Operation(summary = "Get list of logged ownership expenses for a vehicle")
    public ResponseEntity<ApiResponse<List<VehicleExpenseDto>>> getExpenses(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        List<VehicleExpenseDto> expenses = garagePort.getVehicleExpenses(id, userId);
        return ResponseEntity.ok(ApiResponse.success(expenses));
    }

    @PostMapping("/{id}/expenses")
    @Operation(summary = "Log an ownership expense item (Fuel, Charging, Maintenance, Insurance, Tax)")
    public ResponseEntity<ApiResponse<VehicleExpenseDto>> logExpense(
        @PathVariable Long id,
        @Valid @RequestBody LogExpenseRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        VehicleExpenseDto logged = garagePort.logExpense(id, request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(logged));
    }

    @GetMapping("/{id}/tco-analysis")
    @Operation(summary = "Get actual vs theoretical TCO calculation and deviation analysis (TCO_ACTUAL_V1)")
    public ResponseEntity<ApiResponse<ActualTcoReportDto>> getActualTco(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        ActualTcoReportDto report = garagePort.calculateActualTco(id, userId);
        return ResponseEntity.ok(ApiResponse.success(report));
    }
}
