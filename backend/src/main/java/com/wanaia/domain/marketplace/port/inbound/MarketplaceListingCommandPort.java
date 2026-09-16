package com.wanaia.domain.marketplace.port.inbound;

import com.wanaia.domain.marketplace.dto.*;
import com.wanaia.domain.marketplace.model.ListingStatus;

public interface MarketplaceListingCommandPort {
    MarketplaceListingDetailDto createListing(CreateListingRequest request, Long currentUserId);
    MarketplaceListingDetailDto updateListing(Long listingId, UpdateListingRequest request, Long currentUserId, boolean isAdmin);
    MarketplaceListingDetailDto updatePrice(Long listingId, UpdatePriceRequest request, Long currentUserId, boolean isAdmin);
    MarketplaceListingDetailDto updateStatus(Long listingId, ListingStatus newStatus, Long currentUserId, boolean isAdmin);
    void deleteListing(Long listingId, Long currentUserId, boolean isAdmin);
}
