package com.wanaia.domain.marketplace.model;

import com.wanaia.common.base.BaseEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "listing_price_history")
public class ListingPriceHistory extends BaseEntity {

    @Column(name = "listing_id", nullable = false)
    private Long listingId;

    @Column(name = "price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_reason", nullable = false, length = 100)
    private PriceChangeReason changeReason;

    @Column(name = "recorded_by_user_id", nullable = false)
    private Long recordedByUserId;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    public ListingPriceHistory() {}

    public ListingPriceHistory(Long listingId, BigDecimal price, String currencyCode, PriceChangeReason changeReason, Long recordedByUserId) {
        this.listingId = listingId;
        this.price = price;
        this.currencyCode = currencyCode;
        this.changeReason = changeReason;
        this.recordedByUserId = recordedByUserId;
        this.recordedAt = Instant.now();
    }

    public Long getListingId() {
        return listingId;
    }

    public void setListingId(Long listingId) {
        this.listingId = listingId;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public PriceChangeReason getChangeReason() {
        return changeReason;
    }

    public void setChangeReason(PriceChangeReason changeReason) {
        this.changeReason = changeReason;
    }

    public Long getRecordedByUserId() {
        return recordedByUserId;
    }

    public void setRecordedByUserId(Long recordedByUserId) {
        this.recordedByUserId = recordedByUserId;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }
}
