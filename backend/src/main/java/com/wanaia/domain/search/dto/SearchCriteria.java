package com.wanaia.domain.search.dto;

import java.math.BigDecimal;
import java.util.List;

public record SearchCriteria(
    String query,
    String categoryCode,        // CARS, MOTORCYCLES, COMMERCIAL_VANS
    List<String> brandSlugs,
    List<String> bodyStyles,
    List<String> propulsionTypes, // ICE, BEV, HEV, PHEV, MHEV
    List<String> transmissionTypes,
    BigDecimal minPrice,
    BigDecimal maxPrice,
    Integer minReleaseYear,
    Integer maxReleaseYear,
    Integer minSeats,
    Integer minBootCapacityLiters,
    Integer minCombinedPowerHp,
    Double minWltpElectricRangeKm,
    Double maxFuelConsumptionMetric,
    String marketCode,           // MA, FR, GLO
    String locale,               // en, fr, ar
    String sortBy,               // RELEVANCE, WANAIA_SCORE, PRICE_ASC, PRICE_DESC, POWER_DESC, EFFICIENCY_DESC, NEWEST
    int page,
    int size
) {
    public static SearchCriteria defaultCriteria(String query, String marketCode) {
        return new SearchCriteria(
            query,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            (marketCode != null) ? marketCode : "MA",
            "en",
            "RELEVANCE",
            0,
            20
        );
    }
}
