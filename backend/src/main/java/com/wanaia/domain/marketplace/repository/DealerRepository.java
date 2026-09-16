package com.wanaia.domain.marketplace.repository;

import com.wanaia.domain.marketplace.model.Dealer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface DealerRepository extends JpaRepository<Dealer, Long> {
    Optional<Dealer> findBySlug(String slug);
}
