package com.wanaia.domain.marketplace.dto;

import com.wanaia.domain.marketplace.model.SellerType;
import com.wanaia.domain.marketplace.model.VehicleCondition;
import java.math.BigDecimal;
import java.util.List;

public record MarketplaceSearchCriteria(
    String query,
    String categoryCode,
    String marketCode,
    List<String> brandSlugs,
    List<String> modelSlugs,
    List<VehicleCondition> conditions,
    List<SellerType> sellerTypes,
    List<String> cities,
    BigDecimal minPrice,
    BigDecimal maxPrice,
    Integer minMileageKm,
    Integer maxMileageKm,
    Integer minYear,
    Integer maxYear,
    Boolean certifiedOnly,
    String dealRating,
    String sortBy, // RELEVANCE, PRICE_ASC, PRICE_DESC, MILEAGE_ASC, YEAR_DESC, FRESHNESS_DESC
    int page,
    int size
) {}
