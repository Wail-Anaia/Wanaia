package com.wanaia.domain.garage.repository;

import com.wanaia.domain.garage.model.GarageVehicle;
import com.wanaia.domain.garage.model.OwnershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GarageVehicleRepository extends JpaRepository<GarageVehicle, Long> {
    List<GarageVehicle> findByUserId(Long userId);
    Optional<GarageVehicle> findByUuid(UUID uuid);
    Optional<GarageVehicle> findByIdAndUserId(Long id, Long userId);
    Optional<GarageVehicle> findByUuidAndUserId(UUID uuid, Long userId);
    boolean existsByUserIdAndPassportIdAndOwnershipStatusIn(Long userId, Long passportId, Collection<OwnershipStatus> statuses);
}
