package com.wanaia.domain.marketplace.repository;

import com.wanaia.domain.marketplace.model.ListingPriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ListingPriceHistoryRepository extends JpaRepository<ListingPriceHistory, Long> {
    List<ListingPriceHistory> findByListingIdOrderByRecordedAtDesc(Long listingId);
}
