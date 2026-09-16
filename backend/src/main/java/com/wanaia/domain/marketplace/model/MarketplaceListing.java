package com.wanaia.domain.marketplace.model;

import com.wanaia.common.base.BaseEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "marketplace_listings")
public class MarketplaceListing extends BaseEntity {

    @Column(name = "uuid", nullable = false, unique = true, updatable = false)
    private UUID uuid = UUID.randomUUID();

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "slug", nullable = false, unique = true, length = 255)
    private String slug;

    @Column(name = "seller_id", nullable = false)
    private Long sellerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "seller_type", nullable = false, length = 50)
    private SellerType sellerType = SellerType.PRIVATE_SELLER;

    @Column(name = "dealer_id")
    private Long dealerId;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "market_id", nullable = false)
    private Long marketId;

    @Column(name = "passport_id")
    private Long passportId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ListingStatus status = ListingStatus.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(name = "condition", nullable = false, length = 50)
    private VehicleCondition condition = VehicleCondition.USED;

    @Column(name = "asking_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal askingPrice;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode = "MAD";

    @Column(name = "mileage_km")
    private Integer mileageKm;

    @Column(name = "registration_year")
    private Integer registrationYear;

    @Column(name = "registration_month")
    private Integer registrationMonth;

    @Column(name = "exterior_color", length = 50)
    private String exteriorColor;

    @Column(name = "interior_color", length = 50)
    private String interiorColor;

    @Column(name = "vin_masked", length = 50)
    private String vinMasked;

    @Column(name = "vin_hash", length = 64)
    private String vinHash;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "region", length = 100)
    private String region;

    @Column(name = "country_code", nullable = false, length = 3)
    private String countryCode = "MAR";

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_certified", nullable = false)
    private Boolean isCertified = false;

    @Column(name = "listing_quality_score", precision = 5, scale = 2)
    private BigDecimal listingQualityScore = BigDecimal.ZERO;

    @Column(name = "deal_score", precision = 5, scale = 2)
    private BigDecimal dealScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "deal_rating", length = 50)
    private DealRating dealRating = DealRating.INSUFFICIENT_DATA;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "last_verified_at")
    private Instant lastVerifiedAt;

    public MarketplaceListing() {}

    public UUID getUuid() {
        return uuid;
    }

    public void setUuid(UUID uuid) {
        this.uuid = uuid;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public void setSellerId(Long sellerId) {
        this.sellerId = sellerId;
    }

    public SellerType getSellerType() {
        return sellerType;
    }

    public void setSellerType(SellerType sellerType) {
        this.sellerType = sellerType;
    }

    public Long getDealerId() {
        return dealerId;
    }

    public void setDealerId(Long dealerId) {
        this.dealerId = dealerId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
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

    public Long getPassportId() {
        return passportId;
    }

    public void setPassportId(Long passportId) {
        this.passportId = passportId;
    }

    public ListingStatus getStatus() {
        return status;
    }

    public void setStatus(ListingStatus status) {
        this.status = status;
    }

    public VehicleCondition getCondition() {
        return condition;
    }

    public void setCondition(VehicleCondition condition) {
        this.condition = condition;
    }

    public BigDecimal getAskingPrice() {
        return askingPrice;
    }

    public void setAskingPrice(BigDecimal askingPrice) {
        this.askingPrice = askingPrice;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public Integer getMileageKm() {
        return mileageKm;
    }

    public void setMileageKm(Integer mileageKm) {
        this.mileageKm = mileageKm;
    }

    public Integer getRegistrationYear() {
        return registrationYear;
    }

    public void setRegistrationYear(Integer registrationYear) {
        this.registrationYear = registrationYear;
    }

    public Integer getRegistrationMonth() {
        return registrationMonth;
    }

    public void setRegistrationMonth(Integer registrationMonth) {
        this.registrationMonth = registrationMonth;
    }

    public String getExteriorColor() {
        return exteriorColor;
    }

    public void setExteriorColor(String exteriorColor) {
        this.exteriorColor = exteriorColor;
    }

    public String getInteriorColor() {
        return interiorColor;
    }

    public void setInteriorColor(String interiorColor) {
        this.interiorColor = interiorColor;
    }

    public String getVinMasked() {
        return vinMasked;
    }

    public void setVinMasked(String vinMasked) {
        this.vinMasked = vinMasked;
    }

    public String getVinHash() {
        return vinHash;
    }

    public void setVinHash(String vinHash) {
        this.vinHash = vinHash;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getCertified() {
        return isCertified;
    }

    public void setCertified(Boolean certified) {
        isCertified = certified;
    }

    public BigDecimal getListingQualityScore() {
        return listingQualityScore;
    }

    public void setListingQualityScore(BigDecimal listingQualityScore) {
        this.listingQualityScore = listingQualityScore;
    }

    public BigDecimal getDealScore() {
        return dealScore;
    }

    public void setDealScore(BigDecimal dealScore) {
        this.dealScore = dealScore;
    }

    public DealRating getDealRating() {
        return dealRating;
    }

    public void setDealRating(DealRating dealRating) {
        this.dealRating = dealRating;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getLastVerifiedAt() {
        return lastVerifiedAt;
    }

    public void setLastVerifiedAt(Instant lastVerifiedAt) {
        this.lastVerifiedAt = lastVerifiedAt;
    }
}
