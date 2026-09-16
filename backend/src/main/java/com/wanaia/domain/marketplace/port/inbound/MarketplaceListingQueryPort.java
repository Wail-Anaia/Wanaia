package com.wanaia.domain.marketplace.port.inbound;

import com.wanaia.domain.marketplace.dto.*;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface MarketplaceListingQueryPort {
    Optional<MarketplaceListingDetailDto> getListingDetailById(Long listingId);
    Optional<MarketplaceListingDetailDto> getListingDetailBySlug(String slug);
    MarketplaceSearchResponse searchListings(MarketplaceSearchCriteria criteria);
    MarketplaceFacetDistribution getFacets(MarketplaceSearchCriteria criteria);
    MarketplaceSearchResponse getSellerListings(Long sellerId, Pageable pageable);
    MarketplaceSearchResponse getDealerListings(Long dealerId, Pageable pageable);
}
