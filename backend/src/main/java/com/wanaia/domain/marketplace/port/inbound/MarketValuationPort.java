package com.wanaia.domain.marketplace.port.inbound;

import com.wanaia.domain.marketplace.dto.MarketValuationReportDto;
import com.wanaia.domain.marketplace.dto.MarketValuationRequest;

public interface MarketValuationPort {
    MarketValuationReportDto calculateValuation(MarketValuationRequest request);
    MarketValuationReportDto getListingValuation(Long listingId);
}
