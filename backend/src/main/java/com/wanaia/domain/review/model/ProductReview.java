package com.wanaia.domain.review.model;

import com.wanaia.common.base.BaseEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "product_reviews")
public class ProductReview extends BaseEntity {

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "garage_vehicle_id")
    private Long garageVehicleId;

    @Column(name = "passport_id")
    private Long passportId;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 50)
    private ReviewVerificationStatus verificationStatus = ReviewVerificationStatus.UNVERIFIED;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ReviewStatus status = ReviewStatus.PUBLISHED;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "headline", length = 255)
    private String headline;

    @Column(name = "review_text", nullable = false, columnDefinition = "TEXT")
    private String reviewText;

    @Column(name = "pros", columnDefinition = "TEXT")
    private String pros;

    @Column(name = "cons", columnDefinition = "TEXT")
    private String cons;

    @Column(name = "overall_rating", nullable = false, precision = 3, scale = 1)
    private BigDecimal overallRating;

    @Column(name = "reliability_rating", precision = 3, scale = 1)
    private BigDecimal reliabilityRating;

    @Column(name = "comfort_rating", precision = 3, scale = 1)
    private BigDecimal comfortRating;

    @Column(name = "performance_rating", precision = 3, scale = 1)
    private BigDecimal performanceRating;

    @Column(name = "real_world_consumption_rating", precision = 3, scale = 1)
    private BigDecimal realWorldConsumptionRating;

    @Column(name = "reported_consumption_metric", precision = 5, scale = 2)
    private BigDecimal reportedConsumptionMetric;

    @Column(name = "ownership_duration_months")
    private Integer ownershipDurationMonths;

    @Column(name = "mileage_driven_km")
    private Integer mileageDrivenKm;

    @Column(name = "helpful_votes", nullable = false)
    private Integer helpfulVotes = 0;

    @Column(name = "is_recommended", nullable = false)
    private boolean isRecommended = true;

    public ProductReview() {}

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getGarageVehicleId() {
        return garageVehicleId;
    }

    public void setGarageVehicleId(Long garageVehicleId) {
        this.garageVehicleId = garageVehicleId;
    }

    public Long getPassportId() {
        return passportId;
    }

    public void setPassportId(Long passportId) {
        this.passportId = passportId;
    }

    public ReviewVerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(ReviewVerificationStatus verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public ReviewStatus getStatus() {
        return status;
    }

    public void setStatus(ReviewStatus status) {
        this.status = status;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getHeadline() {
        return headline;
    }

    public void setHeadline(String headline) {
        this.headline = headline;
    }

    public String getReviewText() {
        return reviewText;
    }

    public void setReviewText(String reviewText) {
        this.reviewText = reviewText;
    }

    public String getPros() {
        return pros;
    }

    public void setPros(String pros) {
        this.pros = pros;
    }

    public String getCons() {
        return cons;
    }

    public void setCons(String cons) {
        this.cons = cons;
    }

    public BigDecimal getOverallRating() {
        return overallRating;
    }

    public void setOverallRating(BigDecimal overallRating) {
        this.overallRating = overallRating;
    }

    public BigDecimal getReliabilityRating() {
        return reliabilityRating;
    }

    public void setReliabilityRating(BigDecimal reliabilityRating) {
        this.reliabilityRating = reliabilityRating;
    }

    public BigDecimal getComfortRating() {
        return comfortRating;
    }

    public void setComfortRating(BigDecimal comfortRating) {
        this.comfortRating = comfortRating;
    }

    public BigDecimal getPerformanceRating() {
        return performanceRating;
    }

    public void setPerformanceRating(BigDecimal performanceRating) {
        this.performanceRating = performanceRating;
    }

    public BigDecimal getRealWorldConsumptionRating() {
        return realWorldConsumptionRating;
    }

    public void setRealWorldConsumptionRating(BigDecimal realWorldConsumptionRating) {
        this.realWorldConsumptionRating = realWorldConsumptionRating;
    }

    public BigDecimal getReportedConsumptionMetric() {
        return reportedConsumptionMetric;
    }

    public void setReportedConsumptionMetric(BigDecimal reportedConsumptionMetric) {
        this.reportedConsumptionMetric = reportedConsumptionMetric;
    }

    public Integer getOwnershipDurationMonths() {
        return ownershipDurationMonths;
    }

    public void setOwnershipDurationMonths(Integer ownershipDurationMonths) {
        this.ownershipDurationMonths = ownershipDurationMonths;
    }

    public Integer getMileageDrivenKm() {
        return mileageDrivenKm;
    }

    public void setMileageDrivenKm(Integer mileageDrivenKm) {
        this.mileageDrivenKm = mileageDrivenKm;
    }

    public Integer getHelpfulVotes() {
        return helpfulVotes;
    }

    public void setHelpfulVotes(Integer helpfulVotes) {
        this.helpfulVotes = helpfulVotes;
    }

    public boolean isRecommended() {
        return isRecommended;
    }

    public void setRecommended(boolean recommended) {
        isRecommended = recommended;
    }
}
