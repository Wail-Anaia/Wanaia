package com.wanaia.domain.marketplace.repository;

import com.wanaia.domain.marketplace.model.ListingProvenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ListingProvenanceRecordRepository extends JpaRepository<ListingProvenanceRecord, Long> {
    List<ListingProvenanceRecord> findByListingIdOrderByRecordedAtAsc(Long listingId);
}
