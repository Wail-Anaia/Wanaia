package com.wanaia.domain.passport.model;

import com.wanaia.common.base.BaseEntity;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "passport_access_consents")
public class PassportAccessConsent extends BaseEntity {

    @Column(name = "passport_id", nullable = false)
    private Long passportId;

    @Column(name = "grantor_user_id", nullable = false)
    private Long grantorUserId;

    @Column(name = "grantee_user_id")
    private Long granteeUserId;

    @Column(name = "grantee_email", length = 150)
    private String granteeEmail;

    @Column(name = "consent_token", nullable = false, unique = true, length = 64)
    private String consentToken;

    @Enumerated(EnumType.STRING)
    @Column(name = "scope", nullable = false, length = 50)
    private ConsentScope scope = ConsentScope.FULL_HISTORY;

    @Column(name = "purpose", length = 255)
    private String purpose;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ConsentStatus status = ConsentStatus.ACTIVE;

    @Column(name = "granted_at", nullable = false)
    private Instant grantedAt = Instant.now();

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    public PassportAccessConsent() {}

    public Long getPassportId() {
        return passportId;
    }

    public void setPassportId(Long passportId) {
        this.passportId = passportId;
    }

    public Long getGrantorUserId() {
        return grantorUserId;
    }

    public void setGrantorUserId(Long grantorUserId) {
        this.grantorUserId = grantorUserId;
    }

    public Long getGranteeUserId() {
        return granteeUserId;
    }

    public void setGranteeUserId(Long granteeUserId) {
        this.granteeUserId = granteeUserId;
    }

    public String getGranteeEmail() {
        return granteeEmail;
    }

    public void setGranteeEmail(String granteeEmail) {
        this.granteeEmail = granteeEmail;
    }

    public String getConsentToken() {
        return consentToken;
    }

    public void setConsentToken(String consentToken) {
        this.consentToken = consentToken;
    }

    public ConsentScope getScope() {
        return scope;
    }

    public void setScope(ConsentScope scope) {
        this.scope = scope;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public ConsentStatus getStatus() {
        return status;
    }

    public void setStatus(ConsentStatus status) {
        this.status = status;
    }

    public Instant getGrantedAt() {
        return grantedAt;
    }

    public void setGrantedAt(Instant grantedAt) {
        this.grantedAt = grantedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(Instant revokedAt) {
        this.revokedAt = revokedAt;
    }

    public boolean isValid() {
        if (status != ConsentStatus.ACTIVE) return false;
        if (revokedAt != null) return false;
        if (expiresAt != null && expiresAt.isBefore(Instant.now())) return false;
        return true;
    }
}
