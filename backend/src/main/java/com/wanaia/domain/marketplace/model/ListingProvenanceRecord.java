package com.wanaia.domain.marketplace.model;

import com.wanaia.common.base.BaseEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "listing_provenance_records")
public class ListingProvenanceRecord extends BaseEntity {

    @Column(name = "listing_id", nullable = false)
    private Long listingId;

    @Column(name = "field_name", nullable = false, length = 100)
    private String fieldName;

    @Enumerated(EnumType.STRING)
    @Column(name = "provenance_source", nullable = false, length = 50)
    private ListingProvenanceSource provenanceSource;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 50)
    private ListingVerificationStatus verificationStatus = ListingVerificationStatus.UNVERIFIED;

    @Column(name = "confidence_score", nullable = false, precision = 3, scale = 2)
    private BigDecimal confidenceScore = BigDecimal.ONE;

    @Column(name = "evidence_notes", length = 255)
    private String evidenceNotes;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    public ListingProvenanceRecord() {}

    public ListingProvenanceRecord(Long listingId, String fieldName, ListingProvenanceSource provenanceSource, ListingVerificationStatus verificationStatus, BigDecimal confidenceScore, String evidenceNotes) {
        this.listingId = listingId;
        this.fieldName = fieldName;
        this.provenanceSource = provenanceSource;
        this.verificationStatus = verificationStatus;
        this.confidenceScore = confidenceScore != null ? confidenceScore : BigDecimal.ONE;
        this.evidenceNotes = evidenceNotes;
        this.recordedAt = Instant.now();
    }

    public Long getListingId() {
        return listingId;
    }

    public void setListingId(Long listingId) {
        this.listingId = listingId;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public ListingProvenanceSource getProvenanceSource() {
        return provenanceSource;
    }

    public void setProvenanceSource(ListingProvenanceSource provenanceSource) {
        this.provenanceSource = provenanceSource;
    }

    public ListingVerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(ListingVerificationStatus verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public BigDecimal getConfidenceScore() {
        return confidenceScore;
    }

    public void setConfidenceScore(BigDecimal confidenceScore) {
        this.confidenceScore = confidenceScore;
    }

    public String getEvidenceNotes() {
        return evidenceNotes;
    }

    public void setEvidenceNotes(String evidenceNotes) {
        this.evidenceNotes = evidenceNotes;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }
}
