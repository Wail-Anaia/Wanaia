package com.wanaia.domain.garage.model;

import com.wanaia.common.base.BaseEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "garage_vehicles")
public class GarageVehicle extends BaseEntity {

    @Column(name = "uuid", nullable = false, unique = true)
    private UUID uuid = UUID.randomUUID();

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "passport_id")
    private Long passportId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "custom_nickname", length = 100)
    private String customNickname;

    @Column(name = "license_plate_masked", length = 50)
    private String licensePlateMasked;

    @Column(name = "registration_year", nullable = false)
    private Integer registrationYear;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(name = "purchase_price", precision = 12, scale = 2)
    private BigDecimal purchasePrice;

    @Column(name = "purchase_mileage_km")
    private Integer purchaseMileageKm;

    @Column(name = "current_mileage_km", nullable = false)
    private Integer currentMileageKm;

    @Enumerated(EnumType.STRING)
    @Column(name = "ownership_status", nullable = false, length = 50)
    private OwnershipStatus ownershipStatus = OwnershipStatus.OWNED;

    @Column(name = "is_primary_vehicle", nullable = false)
    private boolean isPrimaryVehicle = false;

    public GarageVehicle() {}

    public UUID getUuid() {
        return uuid;
    }

    public void setUuid(UUID uuid) {
        this.uuid = uuid;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getPassportId() {
        return passportId;
    }

    public void setPassportId(Long passportId) {
        this.passportId = passportId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getCustomNickname() {
        return customNickname;
    }

    public void setCustomNickname(String customNickname) {
        this.customNickname = customNickname;
    }

    public String getLicensePlateMasked() {
        return licensePlateMasked;
    }

    public void setLicensePlateMasked(String licensePlateMasked) {
        this.licensePlateMasked = licensePlateMasked;
    }

    public Integer getRegistrationYear() {
        return registrationYear;
    }

    public void setRegistrationYear(Integer registrationYear) {
        this.registrationYear = registrationYear;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public void setPurchasePrice(BigDecimal purchasePrice) {
        this.purchasePrice = purchasePrice;
    }

    public Integer getPurchaseMileageKm() {
        return purchaseMileageKm;
    }

    public void setPurchaseMileageKm(Integer purchaseMileageKm) {
        this.purchaseMileageKm = purchaseMileageKm;
    }

    public Integer getCurrentMileageKm() {
        return currentMileageKm;
    }

    public void setCurrentMileageKm(Integer currentMileageKm) {
        this.currentMileageKm = currentMileageKm;
    }

    public OwnershipStatus getOwnershipStatus() {
        return ownershipStatus;
    }

    public void setOwnershipStatus(OwnershipStatus ownershipStatus) {
        this.ownershipStatus = ownershipStatus;
    }

    public boolean isPrimaryVehicle() {
        return isPrimaryVehicle;
    }

    public void setPrimaryVehicle(boolean primaryVehicle) {
        isPrimaryVehicle = primaryVehicle;
    }
}
