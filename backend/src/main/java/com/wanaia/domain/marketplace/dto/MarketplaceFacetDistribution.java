package com.wanaia.domain.marketplace.dto;

import com.wanaia.domain.search.dto.FacetBucket;
import java.math.BigDecimal;
import java.util.List;

public record MarketplaceFacetDistribution(
    List<FacetBucket> categories,
    List<FacetBucket> brands,
    List<FacetBucket> models,
    List<FacetBucket> conditions,
    List<FacetBucket> sellerTypes,
    List<FacetBucket> cities,
    BigDecimal minPrice,
    BigDecimal maxPrice,
    Integer minMileage,
    Integer maxMileage,
    long totalListings
) {}
