package com.wanaia.domain.marketplace.repository;

import com.wanaia.domain.marketplace.model.ListingStatus;
import com.wanaia.domain.marketplace.model.MarketplaceListing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MarketplaceListingRepository extends JpaRepository<MarketplaceListing, Long>, JpaSpecificationExecutor<MarketplaceListing> {

    Optional<MarketplaceListing> findByUuid(UUID uuid);

    Optional<MarketplaceListing> findBySlug(String slug);

    Page<MarketplaceListing> findBySellerId(Long sellerId, Pageable pageable);

    Page<MarketplaceListing> findByDealerId(Long dealerId, Pageable pageable);

    Page<MarketplaceListing> findByStatus(ListingStatus status, Pageable pageable);

    @Query("SELECT l FROM MarketplaceListing l WHERE l.productId = :productId AND l.status = 'PUBLISHED'")
    List<MarketplaceListing> findPublishedByProductId(@Param("productId") Long productId);

    @Query("SELECT l FROM MarketplaceListing l WHERE l.productId = :productId AND l.registrationYear = :year AND l.status = 'PUBLISHED'")
    List<MarketplaceListing> findPublishedByProductIdAndYear(@Param("productId") Long productId, @Param("year") Integer year);

    long countByProductIdAndStatus(Long productId, ListingStatus status);
}
