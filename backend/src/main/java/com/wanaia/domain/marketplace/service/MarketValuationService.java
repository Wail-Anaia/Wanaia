package com.wanaia.domain.marketplace.service;

import com.wanaia.domain.marketplace.dto.MarketValuationReportDto;
import com.wanaia.domain.marketplace.dto.MarketValuationRequest;
import com.wanaia.domain.marketplace.engine.MarketValuationEngineV1;
import com.wanaia.domain.marketplace.model.MarketplaceListing;
import com.wanaia.domain.marketplace.port.inbound.MarketValuationPort;
import com.wanaia.domain.marketplace.repository.MarketplaceListingRepository;
import com.wanaia.domain.mobility.dto.MobilityProductDetailDto;
import com.wanaia.domain.mobility.port.inbound.MobilityProductQueryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class MarketValuationService implements MarketValuationPort {

    private final MobilityProductQueryPort mobilityProductQueryPort;
    private final MarketplaceListingRepository listingRepository;
    private final MarketValuationEngineV1 valuationEngine;

    public MarketValuationService(
        MobilityProductQueryPort mobilityProductQueryPort,
        MarketplaceListingRepository listingRepository,
        MarketValuationEngineV1 valuationEngine
    ) {
        this.mobilityProductQueryPort = mobilityProductQueryPort;
        this.listingRepository = listingRepository;
        this.valuationEngine = valuationEngine;
    }

    @Override
    public MarketValuationReportDto calculateValuation(MarketValuationRequest request) {
        if (request == null || request.productId() == null) {
            throw new IllegalArgumentException("Valid valuation request with productId is required.");
        }

        MobilityProductDetailDto product = mobilityProductQueryPort.getProductDetailById(request.productId())
            .orElseThrow(() -> new IllegalArgumentException("Canonical product with ID " + request.productId() + " not found."));

        // Use canonical MSRP (or fallback baseline)
        BigDecimal msrp = BigDecimal.valueOf(350000.00); // Standard baseline if unlisted
        if (product.powertrain() != null && product.powertrain().combinedPowerHp() != null) {
            msrp = BigDecimal.valueOf(product.powertrain().combinedPowerHp() * 2500.0);
        }

        // Fetch observed comparable listing prices
        List<BigDecimal> observedPrices = listingRepository.findPublishedByProductId(request.productId())
            .stream()
            .map(MarketplaceListing::getAskingPrice)
            .filter(p -> p != null && p.compareTo(BigDecimal.ZERO) > 0)
            .toList();

        return valuationEngine.calculateValuation(request, msrp, product.variantName(), observedPrices);
    }

    @Override
    public MarketValuationReportDto getListingValuation(Long listingId) {
        MarketplaceListing listing = listingRepository.findById(listingId)
            .orElseThrow(() -> new IllegalArgumentException("Listing with ID " + listingId + " not found."));

        MarketValuationRequest request = new MarketValuationRequest(
            listing.getProductId(),
            listing.getRegistrationYear(),
            listing.getMileageKm(),
            listing.getCondition(),
            listing.getCountryCode(),
            listing.getAskingPrice()
        );

        return calculateValuation(request);
    }
}
