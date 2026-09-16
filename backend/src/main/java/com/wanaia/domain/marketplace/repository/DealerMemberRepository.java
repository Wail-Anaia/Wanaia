package com.wanaia.domain.marketplace.repository;

import com.wanaia.domain.marketplace.model.DealerMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface DealerMemberRepository extends JpaRepository<DealerMember, Long> {
    List<DealerMember> findByDealerId(Long dealerId);
    Optional<DealerMember> findByUserId(Long userId);
    Optional<DealerMember> findByDealerIdAndUserId(Long dealerId, Long userId);
}
