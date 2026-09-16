package com.wanaia.domain.marketplace.model;

import com.wanaia.common.base.BaseEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "dealer_members", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"dealer_id", "user_id"})
})
public class DealerMember extends BaseEntity {

    @Column(name = "dealer_id", nullable = false)
    private Long dealerId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "role", nullable = false, length = 50)
    private String role = "DEALER_SALES";

    public DealerMember() {}

    public DealerMember(Long dealerId, Long userId, String role) {
        this.dealerId = dealerId;
        this.userId = userId;
        this.role = role;
    }

    public Long getDealerId() {
        return dealerId;
    }

    public void setDealerId(Long dealerId) {
        this.dealerId = dealerId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
