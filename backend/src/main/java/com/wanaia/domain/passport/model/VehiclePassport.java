package com.wanaia.domain.passport.model;

import com.wanaia.common.base.BaseEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "vehicle_passports")
public class VehiclePassport extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "vin_hash", nullable = false, unique = true, length = 64)
    private String vinHash;

    @Column(name = "vin_masked", nullable = false, length = 50)
    private String vinMasked;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "market_id", nullable = false)
    private Long marketId;

    @Column(name = "model_year")
    private Integer modelYear;

    @Column(name = "first_registration_date")
    private LocalDate firstRegistrationDate;

    @Column(name = "first_registration_country", length = 3)
    private String firstRegistrationCountry = "MAR";

    @Column(name = "current_mileage_km")
    private Integer currentMileageKm;

    @Column(name = "last_mileage_recorded_at")
    private Instant lastMileageRecordedAt;

    @Column(name = "passport_trust_score", precision = 5, scale = 2)
    private BigDecimal passportTrustScore = BigDecimal.ZERO;

    @Column(name = "trust_confidence_level", precision = 3, scale = 2)
    private BigDecimal trustConfidenceLevel = BigDecimal.valueOf(0.50);

    @Enumerated(EnumType.STRING)
    @Column(name = "trust_tier", nullable = false, length = 50)
    private PassportVerificationTier trustTier = PassportVerificationTier.UNVERIFIED;

    @Column(name = "has_mileage_rollback_anomaly", nullable = false)
    private boolean hasMileageRollbackAnomaly = false;

    public VehiclePassport() {}

    public VehiclePassport(String vinHash, String vinMasked, Long productId, Long marketId, Integer modelYear) {
        this.publicId = UUID.randomUUID();
        this.vinHash = vinHash;
        this.vinMasked = vinMasked;
        this.productId = productId;
        this.marketId = marketId;
        this.modelYear = modelYear;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public void setPublicId(UUID publicId) {
        this.publicId = publicId;
    }

    public String getVinHash() {
        return vinHash;
    }

    public void setVinHash(String vinHash) {
        this.vinHash = vinHash;
    }

    public String getVinMasked() {
        return vinMasked;
    }

    public void setVinMasked(String vinMasked) {
        this.vinMasked = vinMasked;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getMarketId() {
        return marketId;
    }

    public void setMarketId(Long marketId) {
        this.marketId = marketId;
    }

    public Integer getModelYear() {
        return modelYear;
    }

    public void setModelYear(Integer modelYear) {
        this.modelYear = modelYear;
    }

    public LocalDate getFirstRegistrationDate() {
        return firstRegistrationDate;
    }

    public void setFirstRegistrationDate(LocalDate firstRegistrationDate) {
        this.firstRegistrationDate = firstRegistrationDate;
    }

    public String getFirstRegistrationCountry() {
        return firstRegistrationCountry;
    }

    public void setFirstRegistrationCountry(String firstRegistrationCountry) {
        this.firstRegistrationCountry = firstRegistrationCountry;
    }

    public Integer getCurrentMileageKm() {
        return currentMileageKm;
    }

    public void setCurrentMileageKm(Integer currentMileageKm) {
        this.currentMileageKm = currentMileageKm;
    }

    public Instant getLastMileageRecordedAt() {
        return lastMileageRecordedAt;
    }

    public void setLastMileageRecordedAt(Instant lastMileageRecordedAt) {
        this.lastMileageRecordedAt = lastMileageRecordedAt;
    }

    public BigDecimal getPassportTrustScore() {
        return passportTrustScore;
    }

    public void setPassportTrustScore(BigDecimal passportTrustScore) {
        this.passportTrustScore = passportTrustScore;
    }

    public BigDecimal getTrustConfidenceLevel() {
        return trustConfidenceLevel;
    }

    public void setTrustConfidenceLevel(BigDecimal trustConfidenceLevel) {
        this.trustConfidenceLevel = trustConfidenceLevel;
    }

    public PassportVerificationTier getTrustTier() {
        return trustTier;
    }

    public void setTrustTier(PassportVerificationTier trustTier) {
        this.trustTier = trustTier;
    }

    public boolean isHasMileageRollbackAnomaly() {
        return hasMileageRollbackAnomaly;
    }

    public void setHasMileageRollbackAnomaly(boolean hasMileageRollbackAnomaly) {
        this.hasMileageRollbackAnomaly = hasMileageRollbackAnomaly;
    }
}
