package com.wanaia.domain.marketplace.service;

import com.wanaia.domain.marketplace.dto.*;
import com.wanaia.domain.marketplace.engine.ListingQualityCalculatorV1;
import com.wanaia.domain.marketplace.engine.MarketValuationEngineV1;
import com.wanaia.domain.marketplace.engine.MarketplaceRankingAlgorithmV1;
import com.wanaia.domain.marketplace.model.*;
import com.wanaia.domain.marketplace.port.inbound.MarketplaceListingCommandPort;
import com.wanaia.domain.marketplace.port.inbound.MarketplaceListingQueryPort;
import com.wanaia.domain.marketplace.repository.*;
import com.wanaia.domain.mobility.dto.MobilityProductDetailDto;
import com.wanaia.domain.mobility.port.inbound.MobilityProductQueryPort;
import com.wanaia.domain.search.dto.FacetBucket;
import com.wanaia.domain.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Transactional
public class MarketplaceListingService implements MarketplaceListingCommandPort, MarketplaceListingQueryPort {

    private final MarketplaceListingRepository listingRepository;
    private final DealerRepository dealerRepository;
    private final DealerMemberRepository dealerMemberRepository;
    private final ListingPhotoRepository photoRepository;
    private final ListingPriceHistoryRepository priceHistoryRepository;
    private final ListingProvenanceRecordRepository provenanceRepository;
    private final MobilityProductQueryPort mobilityProductQueryPort;
    private final UserRepository userRepository;
    private final ListingQualityCalculatorV1 qualityCalculator;
    private final MarketValuationEngineV1 valuationEngine;
    private final MarketplaceRankingAlgorithmV1 rankingAlgorithm;

    public MarketplaceListingService(
        MarketplaceListingRepository listingRepository,
        DealerRepository dealerRepository,
        DealerMemberRepository dealerMemberRepository,
        ListingPhotoRepository photoRepository,
        ListingPriceHistoryRepository priceHistoryRepository,
        ListingProvenanceRecordRepository provenanceRepository,
        MobilityProductQueryPort mobilityProductQueryPort,
        UserRepository userRepository,
        ListingQualityCalculatorV1 qualityCalculator,
        MarketValuationEngineV1 valuationEngine,
        MarketplaceRankingAlgorithmV1 rankingAlgorithm
    ) {
        this.listingRepository = listingRepository;
        this.dealerRepository = dealerRepository;
        this.dealerMemberRepository = dealerMemberRepository;
        this.photoRepository = photoRepository;
        this.priceHistoryRepository = priceHistoryRepository;
        this.provenanceRepository = provenanceRepository;
        this.mobilityProductQueryPort = mobilityProductQueryPort;
        this.userRepository = userRepository;
        this.qualityCalculator = qualityCalculator;
        this.valuationEngine = valuationEngine;
        this.rankingAlgorithm = rankingAlgorithm;
    }

    @Override
    public MarketplaceListingDetailDto createListing(CreateListingRequest request, Long currentUserId) {
        if (currentUserId == null) {
            throw new IllegalArgumentException("Authenticated user ID is required to create a listing.");
        }

        // Validate canonical product
        MobilityProductDetailDto product = mobilityProductQueryPort.getProductDetailById(request.productId())
            .orElseThrow(() -> new IllegalArgumentException("Product with ID " + request.productId() + " not found."));

        // If dealer listing, verify membership
        if (request.sellerType() == SellerType.DEALER || request.sellerType() == SellerType.CERTIFIED_DEALER) {
            if (request.dealerId() == null) {
                throw new IllegalArgumentException("Dealer ID is required for dealer listings.");
            }
            dealerMemberRepository.findByDealerIdAndUserId(request.dealerId(), currentUserId)
                .orElseThrow(() -> new AccessDeniedException("User is not an authorized member of dealer " + request.dealerId()));
        }

        MarketplaceListing listing = new MarketplaceListing();
        listing.setTitle(request.title());
        listing.setSlug(generateSlug(request.title()));
        listing.setSellerId(currentUserId);
        listing.setSellerType(request.sellerType());
        listing.setDealerId(request.dealerId());
        listing.setCategoryId(request.categoryId());
        listing.setProductId(request.productId());
        listing.setMarketId(request.marketId());
        listing.setPassportId(request.passportId());
        listing.setStatus(ListingStatus.DRAFT);
        listing.setCondition(request.condition());
        listing.setAskingPrice(request.askingPrice());
        listing.setCurrencyCode(request.currencyCode() != null ? request.currencyCode() : "MAD");
        listing.setMileageKm(request.mileageKm());
        listing.setRegistrationYear(request.registrationYear());
        listing.setRegistrationMonth(request.registrationMonth());
        listing.setExteriorColor(request.exteriorColor());
        listing.setInteriorColor(request.interiorColor());
        if (request.vin() != null && !request.vin().isBlank()) {
            listing.setVinMasked(maskVin(request.vin()));
            listing.setVinHash(hashVin(request.vin()));
        }
        listing.setCity(request.city());
        listing.setRegion(request.region());
        listing.setCountryCode(request.countryCode() != null ? request.countryCode() : "MAR");
        listing.setDescription(request.description());
        listing.setCertified(request.sellerType() == SellerType.CERTIFIED_DEALER);

        MarketplaceListing saved = listingRepository.save(listing);

        // 1. Photos
        List<ListingPhoto> photos = new ArrayList<>();
        if (request.photoUrls() != null && !request.photoUrls().isEmpty()) {
            int order = 1;
            for (String url : request.photoUrls()) {
                ListingPhoto photo = new ListingPhoto(saved.getId(), url, url, null, order, order == 1, false);
                photos.add(photoRepository.save(photo));
                order++;
            }
        }

        // 2. Price History
        ListingPriceHistory priceEvent = new ListingPriceHistory(
            saved.getId(),
            saved.getAskingPrice(),
            saved.getCurrencyCode(),
            PriceChangeReason.INITIAL_LISTING,
            currentUserId
        );
        priceHistoryRepository.save(priceEvent);

        // 3. Provenance Records
        ListingProvenanceSource source = (request.sellerType() == SellerType.PRIVATE_SELLER)
            ? ListingProvenanceSource.SELLER_DECLARED
            : ListingProvenanceSource.DEALER_VERIFIED;
        ListingVerificationStatus vStatus = (request.sellerType() == SellerType.CERTIFIED_DEALER)
            ? ListingVerificationStatus.VERIFIED
            : ListingVerificationStatus.UNVERIFIED;

        provenanceRepository.save(new ListingProvenanceRecord(saved.getId(), "ASKING_PRICE", source, vStatus, BigDecimal.ONE, "Initial listing price"));
        if (saved.getMileageKm() != null) {
            provenanceRepository.save(new ListingProvenanceRecord(saved.getId(), "MILEAGE", source, vStatus, BigDecimal.valueOf(0.90), "Odometer reading"));
        }
        provenanceRepository.save(new ListingProvenanceRecord(saved.getId(), "SPECIFICATIONS", ListingProvenanceSource.CATALOG_GROUNDED, ListingVerificationStatus.VERIFIED, BigDecimal.ONE, "Grounded to " + product.variantName()));

        // 4. Calculate initial Quality Score
        ListingQualityBreakdownDto quality = qualityCalculator.calculateQuality(saved, photos.size(), 0, true);
        saved.setListingQualityScore(quality.overallScore());
        listingRepository.save(saved);

        return mapToDetailDto(saved, product);
    }

    @Override
    public MarketplaceListingDetailDto updateListing(Long listingId, UpdateListingRequest request, Long currentUserId, boolean isAdmin) {
        MarketplaceListing listing = listingRepository.findById(listingId)
            .orElseThrow(() -> new IllegalArgumentException("Listing with ID " + listingId + " not found."));

        verifyOwnership(listing, currentUserId, isAdmin);

        if (request.title() != null && !request.title().isBlank()) listing.setTitle(request.title());
        if (request.condition() != null) listing.setCondition(request.condition());
        if (request.mileageKm() != null) listing.setMileageKm(request.mileageKm());
        if (request.registrationYear() != null) listing.setRegistrationYear(request.registrationYear());
        if (request.registrationMonth() != null) listing.setRegistrationMonth(request.registrationMonth());
        if (request.exteriorColor() != null) listing.setExteriorColor(request.exteriorColor());
        if (request.interiorColor() != null) listing.setInteriorColor(request.interiorColor());
        if (request.city() != null) listing.setCity(request.city());
        if (request.region() != null) listing.setRegion(request.region());
        if (request.description() != null) listing.setDescription(request.description());

        if (request.askingPrice() != null && request.askingPrice().compareTo(listing.getAskingPrice()) != 0) {
            PriceChangeReason reason = request.askingPrice().compareTo(listing.getAskingPrice()) < 0
                ? PriceChangeReason.PRICE_REDUCTION
                : PriceChangeReason.PRICE_INCREASE;
            listing.setAskingPrice(request.askingPrice());
            priceHistoryRepository.save(new ListingPriceHistory(listing.getId(), request.askingPrice(), listing.getCurrencyCode(), reason, currentUserId));
        }

        if (request.photoUrls() != null) {
            photoRepository.deleteByListingId(listing.getId());
            int order = 1;
            for (String url : request.photoUrls()) {
                photoRepository.save(new ListingPhoto(listing.getId(), url, url, null, order, order == 1, false));
                order++;
            }
        }

        List<ListingPhoto> photos = photoRepository.findByListingIdOrderByDisplayOrderAsc(listing.getId());
        ListingQualityBreakdownDto quality = qualityCalculator.calculateQuality(listing, photos.size(), 0, true);
        listing.setListingQualityScore(quality.overallScore());

        MarketplaceListing saved = listingRepository.save(listing);
        MobilityProductDetailDto product = mobilityProductQueryPort.getProductDetailById(saved.getProductId()).orElse(null);
        return mapToDetailDto(saved, product);
    }

    @Override
    public MarketplaceListingDetailDto updatePrice(Long listingId, UpdatePriceRequest request, Long currentUserId, boolean isAdmin) {
        MarketplaceListing listing = listingRepository.findById(listingId)
            .orElseThrow(() -> new IllegalArgumentException("Listing with ID " + listingId + " not found."));

        verifyOwnership(listing, currentUserId, isAdmin);

        listing.setAskingPrice(request.newPrice());
        priceHistoryRepository.save(new ListingPriceHistory(listing.getId(), request.newPrice(), listing.getCurrencyCode(), request.reason(), currentUserId));

        // Recompute Deal Score against valuation
        MobilityProductDetailDto product = mobilityProductQueryPort.getProductDetailById(listing.getProductId()).orElse(null);
        if (product != null) {
            BigDecimal msrp = BigDecimal.valueOf(product.powertrain() != null && product.powertrain().combinedPowerHp() != null ? product.powertrain().combinedPowerHp() * 2500.0 : 300000.0);
            List<BigDecimal> observed = listingRepository.findPublishedByProductId(listing.getProductId()).stream().map(MarketplaceListing::getAskingPrice).filter(Objects::nonNull).toList();
            MarketValuationReportDto val = valuationEngine.calculateValuation(
                new MarketValuationRequest(listing.getProductId(), listing.getRegistrationYear(), listing.getMileageKm(), listing.getCondition(), listing.getCountryCode(), request.newPrice()),
                msrp, product.variantName(), observed
            );
            listing.setDealScore(val.computedDealScore());
            try {
                listing.setDealRating(DealRating.valueOf(val.computedDealRating()));
            } catch (Exception ignored) {
                listing.setDealRating(DealRating.INSUFFICIENT_DATA);
            }
        }

        MarketplaceListing saved = listingRepository.save(listing);
        return mapToDetailDto(saved, product);
    }

    @Override
    public MarketplaceListingDetailDto updateStatus(Long listingId, ListingStatus newStatus, Long currentUserId, boolean isAdmin) {
        MarketplaceListing listing = listingRepository.findById(listingId)
            .orElseThrow(() -> new IllegalArgumentException("Listing with ID " + listingId + " not found."));

        verifyOwnership(listing, currentUserId, isAdmin);

        // Lifecycle state machine checks
        if (newStatus == ListingStatus.PUBLISHED) {
            if (listing.getAskingPrice() == null || listing.getAskingPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalStateException("Cannot publish listing without a valid asking price.");
            }
            if (listing.getCity() == null || listing.getCity().isBlank()) {
                throw new IllegalStateException("Cannot publish listing without a specified location.");
            }
            listing.setPublishedAt(Instant.now());
            listing.setExpiresAt(Instant.now().plus(30, ChronoUnit.DAYS));
            listing.setLastVerifiedAt(Instant.now());
        }

        listing.setStatus(newStatus);
        MarketplaceListing saved = listingRepository.save(listing);
        MobilityProductDetailDto product = mobilityProductQueryPort.getProductDetailById(saved.getProductId()).orElse(null);
        return mapToDetailDto(saved, product);
    }

    @Override
    public void deleteListing(Long listingId, Long currentUserId, boolean isAdmin) {
        MarketplaceListing listing = listingRepository.findById(listingId)
            .orElseThrow(() -> new IllegalArgumentException("Listing with ID " + listingId + " not found."));

        verifyOwnership(listing, currentUserId, isAdmin);
        listing.setStatus(ListingStatus.REMOVED);
        listingRepository.save(listing);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MarketplaceListingDetailDto> getListingDetailById(Long listingId) {
        return listingRepository.findById(listingId)
            .map(listing -> {
                MobilityProductDetailDto product = mobilityProductQueryPort.getProductDetailById(listing.getProductId()).orElse(null);
                return mapToDetailDto(listing, product);
            });
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MarketplaceListingDetailDto> getListingDetailBySlug(String slug) {
        return listingRepository.findBySlug(slug)
            .map(listing -> {
                MobilityProductDetailDto product = mobilityProductQueryPort.getProductDetailById(listing.getProductId()).orElse(null);
                return mapToDetailDto(listing, product);
            });
    }

    @Override
    @Transactional(readOnly = true)
    public MarketplaceSearchResponse searchListings(MarketplaceSearchCriteria criteria) {
        long start = System.currentTimeMillis();
        Specification<MarketplaceListing> spec = buildSpecification(criteria);

        List<MarketplaceListing> allMatching = listingRepository.findAll(spec);

        // Sort dynamically using MarketplaceRankingAlgorithmV1 or requested sort
        List<MarketplaceListingSummaryDto> sortedItems = allMatching.stream()
            .map(this::mapToSummaryDto)
            .sorted((a, b) -> {
                if ("PRICE_ASC".equalsIgnoreCase(criteria.sortBy())) {
                    return a.askingPrice().compareTo(b.askingPrice());
                } else if ("PRICE_DESC".equalsIgnoreCase(criteria.sortBy())) {
                    return b.askingPrice().compareTo(a.askingPrice());
                } else if ("MILEAGE_ASC".equalsIgnoreCase(criteria.sortBy())) {
                    return Integer.compare(a.mileageKm() != null ? a.mileageKm() : 0, b.mileageKm() != null ? b.mileageKm() : 0);
                } else if ("YEAR_DESC".equalsIgnoreCase(criteria.sortBy())) {
                    return Integer.compare(b.registrationYear() != null ? b.registrationYear() : 0, a.registrationYear() != null ? a.registrationYear() : 0);
                } else if ("FRESHNESS_DESC".equalsIgnoreCase(criteria.sortBy())) {
                    return (b.publishedAt() != null && a.publishedAt() != null) ? b.publishedAt().compareTo(a.publishedAt()) : 0;
                } else {
                    // Default RELEVANCE via MarketplaceRankingAlgorithmV1
                    double rankA = rankingAlgorithm.calculateRankingScore(
                        calculateQueryRelevance(criteria.query(), a.title()),
                        a.dealScore(),
                        a.listingQualityScore(),
                        a.publishedAt(),
                        parseSellerType(a.sellerType()),
                        DealerVerificationLevel.BASIC_VERIFIED
                    );
                    double rankB = rankingAlgorithm.calculateRankingScore(
                        calculateQueryRelevance(criteria.query(), b.title()),
                        b.dealScore(),
                        b.listingQualityScore(),
                        b.publishedAt(),
                        parseSellerType(b.sellerType()),
                        DealerVerificationLevel.BASIC_VERIFIED
                    );
                    return Double.compare(rankB, rankA);
                }
            })
            .toList();

        int page = criteria.page() > 0 ? criteria.page() : 0;
        int size = criteria.size() > 0 ? criteria.size() : 20;
        int total = sortedItems.size();
        int fromIndex = Math.min(page * size, total);
        int toIndex = Math.min(fromIndex + size, total);
        List<MarketplaceListingSummaryDto> pagedItems = sortedItems.subList(fromIndex, toIndex);

        MarketplaceFacetDistribution facets = getFacets(criteria);
        long execTime = System.currentTimeMillis() - start;

        return new MarketplaceSearchResponse(
            pagedItems,
            facets,
            page,
            size,
            total,
            (int) Math.ceil((double) total / size),
            toIndex >= total,
            execTime,
            rankingAlgorithm.getVersion()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public MarketplaceFacetDistribution getFacets(MarketplaceSearchCriteria criteria) {
        Specification<MarketplaceListing> spec = buildSpecification(criteria);
        List<MarketplaceListing> matches = listingRepository.findAll(spec);

        Map<String, Long> cityCounts = new HashMap<>();
        Map<String, Long> conditionCounts = new HashMap<>();
        Map<String, Long> sellerTypeCounts = new HashMap<>();
        final BigDecimal[] minPrice = {null};
        final BigDecimal[] maxPrice = {null};
        final Integer[] minKm = {null};
        final Integer[] maxKm = {null};

        for (MarketplaceListing l : matches) {
            if (l.getCity() != null) cityCounts.put(l.getCity(), cityCounts.getOrDefault(l.getCity(), 0L) + 1);
            if (l.getCondition() != null) conditionCounts.put(l.getCondition().name(), conditionCounts.getOrDefault(l.getCondition().name(), 0L) + 1);
            if (l.getSellerType() != null) sellerTypeCounts.put(l.getSellerType().name(), sellerTypeCounts.getOrDefault(l.getSellerType().name(), 0L) + 1);

            if (l.getAskingPrice() != null) {
                if (minPrice[0] == null || l.getAskingPrice().compareTo(minPrice[0]) < 0) minPrice[0] = l.getAskingPrice();
                if (maxPrice[0] == null || l.getAskingPrice().compareTo(maxPrice[0]) > 0) maxPrice[0] = l.getAskingPrice();
            }
            if (l.getMileageKm() != null) {
                if (minKm[0] == null || l.getMileageKm() < minKm[0]) minKm[0] = l.getMileageKm();
                if (maxKm[0] == null || l.getMileageKm() > maxKm[0]) maxKm[0] = l.getMileageKm();
            }
        }

        List<FacetBucket> cities = cityCounts.entrySet().stream()
            .map(e -> new FacetBucket(e.getKey(), e.getKey(), e.getValue()))
            .sorted((a, b) -> Long.compare(b.count(), a.count())).toList();

        List<FacetBucket> conditions = conditionCounts.entrySet().stream()
            .map(e -> new FacetBucket(e.getKey(), e.getKey(), e.getValue()))
            .sorted((a, b) -> Long.compare(b.count(), a.count())).toList();

        List<FacetBucket> sellerTypes = sellerTypeCounts.entrySet().stream()
            .map(e -> new FacetBucket(e.getKey(), e.getKey(), e.getValue()))
            .sorted((a, b) -> Long.compare(b.count(), a.count())).toList();

        return new MarketplaceFacetDistribution(
            Collections.emptyList(),
            Collections.emptyList(),
            Collections.emptyList(),
            conditions,
            sellerTypes,
            cities,
            minPrice[0],
            maxPrice[0],
            minKm[0],
            maxKm[0],
            matches.size()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public MarketplaceSearchResponse getSellerListings(Long sellerId, Pageable pageable) {
        Page<MarketplaceListing> page = listingRepository.findBySellerId(sellerId, pageable);
        List<MarketplaceListingSummaryDto> items = page.getContent().stream().map(this::mapToSummaryDto).toList();
        return new MarketplaceSearchResponse(items, null, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages(), page.isLast(), 10, rankingAlgorithm.getVersion());
    }

    @Override
    @Transactional(readOnly = true)
    public MarketplaceSearchResponse getDealerListings(Long dealerId, Pageable pageable) {
        Page<MarketplaceListing> page = listingRepository.findByDealerId(dealerId, pageable);
        List<MarketplaceListingSummaryDto> items = page.getContent().stream().map(this::mapToSummaryDto).toList();
        return new MarketplaceSearchResponse(items, null, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages(), page.isLast(), 10, rankingAlgorithm.getVersion());
    }

    // Helper methods
    private void verifyOwnership(MarketplaceListing listing, Long currentUserId, boolean isAdmin) {
        if (isAdmin) return;
        if (listing.getSellerId().equals(currentUserId)) return;
        if (listing.getDealerId() != null) {
            boolean isMember = dealerMemberRepository.findByDealerIdAndUserId(listing.getDealerId(), currentUserId).isPresent();
            if (isMember) return;
        }
        throw new AccessDeniedException("You are not authorized to modify this marketplace listing.");
    }

    private Specification<MarketplaceListing> buildSpecification(MarketplaceSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), ListingStatus.PUBLISHED));

            if (criteria != null) {
                if (criteria.query() != null && !criteria.query().isBlank()) {
                    predicates.add(cb.like(cb.lower(root.get("title")), "%" + criteria.query().trim().toLowerCase() + "%"));
                }
                if (criteria.cities() != null && !criteria.cities().isEmpty()) {
                    predicates.add(root.get("city").in(criteria.cities()));
                }
                if (criteria.conditions() != null && !criteria.conditions().isEmpty()) {
                    predicates.add(root.get("condition").in(criteria.conditions()));
                }
                if (criteria.sellerTypes() != null && !criteria.sellerTypes().isEmpty()) {
                    predicates.add(root.get("sellerType").in(criteria.sellerTypes()));
                }
                if (criteria.minPrice() != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("askingPrice"), criteria.minPrice()));
                }
                if (criteria.maxPrice() != null) {
                    predicates.add(cb.lessThanOrEqualTo(root.get("askingPrice"), criteria.maxPrice()));
                }
                if (criteria.minMileageKm() != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("mileageKm"), criteria.minMileageKm()));
                }
                if (criteria.maxMileageKm() != null) {
                    predicates.add(cb.lessThanOrEqualTo(root.get("mileageKm"), criteria.maxMileageKm()));
                }
                if (criteria.minYear() != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("registrationYear"), criteria.minYear()));
                }
                if (criteria.maxYear() != null) {
                    predicates.add(cb.lessThanOrEqualTo(root.get("registrationYear"), criteria.maxYear()));
                }
                if (Boolean.TRUE.equals(criteria.certifiedOnly())) {
                    predicates.add(cb.isTrue(root.get("isCertified")));
                }
                if (criteria.dealRating() != null && !criteria.dealRating().isBlank()) {
                    try {
                        predicates.add(cb.equal(root.get("dealRating"), DealRating.valueOf(criteria.dealRating())));
                    } catch (Exception ignored) {}
                }
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    private double calculateQueryRelevance(String query, String title) {
        if (query == null || query.isBlank() || title == null) return 100.0;
        String q = query.trim().toLowerCase();
        String t = title.toLowerCase();
        if (t.equals(q)) return 100.0;
        if (t.startsWith(q)) return 85.0;
        if (t.contains(q)) return 70.0;
        return 50.0;
    }

    private SellerType parseSellerType(String s) {
        try {
            return SellerType.valueOf(s);
        } catch (Exception e) {
            return SellerType.PRIVATE_SELLER;
        }
    }

    private MarketplaceListingSummaryDto mapToSummaryDto(MarketplaceListing listing) {
        List<ListingPhoto> photos = photoRepository.findByListingIdOrderByDisplayOrderAsc(listing.getId());
        String primaryPhoto = photos.stream().filter(ListingPhoto::getPrimary).findFirst().map(ListingPhoto::getPhotoUrl)
            .orElse(!photos.isEmpty() ? photos.get(0).getPhotoUrl() : null);

        String dealerName = null;
        if (listing.getDealerId() != null) {
            dealerName = dealerRepository.findById(listing.getDealerId()).map(Dealer::getName).orElse(null);
        }

        return new MarketplaceListingSummaryDto(
            listing.getId(),
            listing.getUuid(),
            listing.getTitle(),
            listing.getSlug(),
            "CAR",
            "Brand",
            "Model",
            "Variant",
            listing.getCondition().name(),
            listing.getAskingPrice(),
            listing.getCurrencyCode(),
            listing.getMileageKm(),
            listing.getRegistrationYear(),
            listing.getCity(),
            listing.getRegion(),
            primaryPhoto,
            listing.getSellerType().name(),
            dealerName,
            Boolean.TRUE.equals(listing.getCertified()),
            listing.getListingQualityScore(),
            listing.getDealScore(),
            listing.getDealRating() != null ? listing.getDealRating().name() : "INSUFFICIENT_DATA",
            listing.getPublishedAt()
        );
    }

    private MarketplaceListingDetailDto mapToDetailDto(MarketplaceListing listing, MobilityProductDetailDto product) {
        List<ListingPhotoDto> photos = photoRepository.findByListingIdOrderByDisplayOrderAsc(listing.getId()).stream()
            .map(p -> new ListingPhotoDto(p.getId(), p.getPhotoUrl(), p.getThumbnailUrl(), p.getCaption(), p.getDisplayOrder(), p.getPrimary(), p.getVerified()))
            .toList();

        List<ListingPriceHistoryDto> history = priceHistoryRepository.findByListingIdOrderByRecordedAtDesc(listing.getId()).stream()
            .map(h -> new ListingPriceHistoryDto(h.getId(), h.getPrice(), h.getCurrencyCode(), h.getChangeReason().name(), h.getRecordedAt()))
            .toList();

        List<ListingProvenanceDto> provenance = provenanceRepository.findByListingIdOrderByRecordedAtAsc(listing.getId()).stream()
            .map(pr -> new ListingProvenanceDto(pr.getFieldName(), pr.getProvenanceSource().name(), pr.getVerificationStatus().name(), pr.getConfidenceScore(), pr.getEvidenceNotes(), pr.getRecordedAt()))
            .toList();

        DealerDto dealerDto = null;
        if (listing.getDealerId() != null) {
            dealerDto = dealerRepository.findById(listing.getDealerId())
                .map(d -> new DealerDto(d.getId(), d.getName(), d.getSlug(), d.getCity(), d.getAddress(), d.getPhonePublic(), d.getEmailPublic(), d.getWebsiteUrl(), d.getLogoUrl(), d.getVerificationLevel().name(), d.getRating(), d.getReviewCount()))
                .orElse(null);
        }

        PublicSellerDto sellerDto = userRepository.findById(listing.getSellerId())
            .map(u -> new PublicSellerDto(u.getId(), u.getDisplayName() != null ? u.getDisplayName() : "Vendeur Particulier", listing.getSellerType().name(), listing.getCity(), true, "2024"))
            .orElse(new PublicSellerDto(listing.getSellerId(), "Vendeur WANAIA", listing.getSellerType().name(), listing.getCity(), false, "2024"));

        ListingQualityBreakdownDto quality = qualityCalculator.calculateQuality(listing, photos.size(), 0, !provenance.isEmpty());

        MarketValuationReportDto valuation = null;
        if (product != null) {
            BigDecimal msrp = BigDecimal.valueOf(product.powertrain() != null && product.powertrain().combinedPowerHp() != null ? product.powertrain().combinedPowerHp() * 2500.0 : 300000.0);
            List<BigDecimal> observed = listingRepository.findPublishedByProductId(listing.getProductId()).stream().map(MarketplaceListing::getAskingPrice).filter(Objects::nonNull).toList();
            valuation = valuationEngine.calculateValuation(
                new MarketValuationRequest(listing.getProductId(), listing.getRegistrationYear(), listing.getMileageKm(), listing.getCondition(), listing.getCountryCode(), listing.getAskingPrice()),
                msrp, product.variantName(), observed
            );
        }

        return new MarketplaceListingDetailDto(
            listing.getId(),
            listing.getUuid(),
            listing.getTitle(),
            listing.getSlug(),
            listing.getStatus().name(),
            listing.getCondition().name(),
            listing.getAskingPrice(),
            listing.getCurrencyCode(),
            listing.getMileageKm(),
            listing.getRegistrationYear(),
            listing.getRegistrationMonth(),
            listing.getExteriorColor(),
            listing.getInteriorColor(),
            listing.getVinMasked(),
            listing.getCity(),
            listing.getRegion(),
            listing.getCountryCode(),
            listing.getDescription(),
            Boolean.TRUE.equals(listing.getCertified()),
            listing.getListingQualityScore(),
            listing.getDealScore(),
            listing.getDealRating() != null ? listing.getDealRating().name() : "INSUFFICIENT_DATA",
            listing.getPublishedAt(),
            listing.getExpiresAt(),
            listing.getLastVerifiedAt(),
            listing.getCreatedAt(),
            product,
            sellerDto,
            dealerDto,
            photos,
            history,
            provenance,
            quality,
            valuation
        );
    }

    private String generateSlug(String title) {
        String base = title.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return base + "-" + System.currentTimeMillis() % 10000;
    }

    private String maskVin(String vin) {
        if (vin == null || vin.length() < 8) return "VIN***";
        return vin.substring(0, 5) + "***" + vin.substring(vin.length() - 4);
    }

    private String hashVin(String vin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(vin.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return String.valueOf(vin.hashCode());
        }
    }
}
