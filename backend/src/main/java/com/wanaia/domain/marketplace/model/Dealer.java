package com.wanaia.domain.marketplace.model;

import com.wanaia.common.base.BaseEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "dealers")
public class Dealer extends BaseEntity {

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "slug", nullable = false, unique = true, length = 200)
    private String slug;

    @Column(name = "business_reg_number", length = 100)
    private String businessRegNumber;

    @Column(name = "tax_id", length = 100)
    private String taxId;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "address")
    private String address;

    @Column(name = "phone_public", length = 50)
    private String phonePublic;

    @Column(name = "email_public", length = 100)
    private String emailPublic;

    @Column(name = "website_url")
    private String websiteUrl;

    @Column(name = "logo_url")
    private String logoUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_level", nullable = false, length = 50)
    private DealerVerificationLevel verificationLevel = DealerVerificationLevel.UNVERIFIED;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "rating", precision = 3, scale = 2)
    private BigDecimal rating = BigDecimal.ZERO;

    @Column(name = "review_count")
    private Integer reviewCount = 0;

    public Dealer() {}

    public Dealer(String name, String slug, String city, DealerVerificationLevel verificationLevel) {
        this.name = name;
        this.slug = slug;
        this.city = city;
        this.verificationLevel = verificationLevel;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getBusinessRegNumber() {
        return businessRegNumber;
    }

    public void setBusinessRegNumber(String businessRegNumber) {
        this.businessRegNumber = businessRegNumber;
    }

    public String getTaxId() {
        return taxId;
    }

    public void setTaxId(String taxId) {
        this.taxId = taxId;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhonePublic() {
        return phonePublic;
    }

    public void setPhonePublic(String phonePublic) {
        this.phonePublic = phonePublic;
    }

    public String getEmailPublic() {
        return emailPublic;
    }

    public void setEmailPublic(String emailPublic) {
        this.emailPublic = emailPublic;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public void setWebsiteUrl(String websiteUrl) {
        this.websiteUrl = websiteUrl;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }

    public DealerVerificationLevel getVerificationLevel() {
        return verificationLevel;
    }

    public void setVerificationLevel(DealerVerificationLevel verificationLevel) {
        this.verificationLevel = verificationLevel;
    }

    public Boolean getActive() {
        return isActive;
    }

    public void setActive(Boolean active) {
        isActive = active;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public void setRating(BigDecimal rating) {
        this.rating = rating;
    }

    public Integer getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(Integer reviewCount) {
        this.reviewCount = reviewCount;
    }
}
