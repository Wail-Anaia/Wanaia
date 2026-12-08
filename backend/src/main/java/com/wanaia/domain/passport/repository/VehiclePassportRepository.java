package com.wanaia.domain.passport.repository;

import com.wanaia.domain.passport.model.VehiclePassport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface VehiclePassportRepository extends JpaRepository<VehiclePassport, Long> {
    Optional<VehiclePassport> findByPublicId(UUID publicId);
    Optional<VehiclePassport> findByVinHash(String vinHash);
    Optional<VehiclePassport> findByProductId(Long productId);
    boolean existsByVinHash(String vinHash);
}
