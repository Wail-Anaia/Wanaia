package com.wanaia.domain.search.repository;

import com.wanaia.domain.search.dto.*;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

@Component
public class PostgresSearchRepository implements SearchRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public PostgresSearchRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<SearchResultItemDto> searchProducts(SearchCriteria criteria) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        StringBuilder sql = new StringBuilder("""
            SELECT 
                p.id AS product_id,
                p.slug AS product_slug,
                b.name AS brand_name,
                b.slug AS brand_slug,
                m.name AS model_name,
                m.slug AS model_slug,
                p.variant_name,
                c.code AS category_code,
                p.body_style,
                my.year AS release_year,
                pt.propulsion_type,
                pt.drive_layout AS transmission_type,
                pt.combined_power_hp,
                pt.wltp_consumption_metric,
                pt.ev_range_wltp_km AS electric_range_wltp_km,
                p.seat_count,
                p.boot_capacity_liters,
                p.safety_rating_ncap,
                ma.msrp_base_price AS local_price,
                ma.currency_code,
                -- Text relevance calculation
                CASE 
                    WHEN :hasQuery = false THEN 100.0
                    WHEN LOWER(b.name || ' ' || m.name || ' ' || p.variant_name) = LOWER(:normalizedQuery) THEN 100.0
                    WHEN LOWER(b.name || ' ' || m.name) LIKE LOWER(:prefixQuery) THEN 85.0
                    WHEN LOWER(p.variant_name) LIKE LOWER(:prefixQuery) THEN 80.0
                    WHEN LOWER(b.name || ' ' || m.name || ' ' || p.variant_name) LIKE LOWER(:containsQuery) THEN 70.0
                    ELSE GREATEST(
                        COALESCE(similarity(b.name, :normalizedQuery), 0.0),
                        COALESCE(similarity(m.name, :normalizedQuery), 0.0),
                        COALESCE(similarity(p.variant_name, :normalizedQuery), 0.0)
                    ) * 60.0
                END AS text_relevance,
                CASE 
                    WHEN :hasQuery = false THEN 'FILTER_MATCH'
                    WHEN LOWER(b.name || ' ' || m.name || ' ' || p.variant_name) = LOWER(:normalizedQuery) THEN 'EXACT'
                    WHEN LOWER(b.name || ' ' || m.name) LIKE LOWER(:prefixQuery) THEN 'PREFIX'
                    WHEN LOWER(b.name || ' ' || m.name || ' ' || p.variant_name) LIKE LOWER(:containsQuery) THEN 'PREFIX'
                    ELSE 'FUZZY'
                END AS match_type
            FROM mobility_products p
            JOIN generations g ON p.generation_id = g.id
            JOIN models m ON g.model_id = m.id
            JOIN brands b ON m.brand_id = b.id
            JOIN mobility_categories c ON b.category_id = c.id
            LEFT JOIN powertrain_configurations pt ON p.powertrain_config_id = pt.id
            LEFT JOIN market_availabilities ma ON ma.product_id = p.id
            LEFT JOIN markets mkt ON ma.market_id = mkt.id AND (mkt.code = :marketCode OR :marketCode IS NULL)
            LEFT JOIN model_years my ON ma.model_year_id = my.id
            WHERE p.is_active = true
        """);

        applySearchFilters(sql, params, criteria);

        return jdbcTemplate.query(sql.toString(), params, (rs, rowNum) -> {
            double relevance = rs.getDouble("text_relevance");
            return new SearchResultItemDto(
                rs.getLong("product_id"),
                rs.getString("product_slug"),
                rs.getString("brand_name"),
                rs.getString("brand_slug"),
                rs.getString("model_name"),
                rs.getString("model_slug"),
                rs.getString("variant_name"),
                rs.getString("category_code"),
                rs.getString("body_style"),
                getIntegerOrNull(rs, "release_year"),
                rs.getString("propulsion_type"),
                rs.getString("transmission_type"),
                getIntegerOrNull(rs, "combined_power_hp"),
                getDoubleOrNull(rs, "wltp_consumption_metric"),
                getDoubleOrNull(rs, "electric_range_wltp_km"),
                getIntegerOrNull(rs, "seat_count"),
                getIntegerOrNull(rs, "boot_capacity_liters"),
                getDoubleOrNull(rs, "safety_rating_ncap"),
                rs.getBigDecimal("local_price"),
                rs.getString("currency_code"),
                80.0,
                relevance,
                rs.getString("match_type")
            );
        });
    }

    private static Double getDoubleOrNull(java.sql.ResultSet rs, String col) throws java.sql.SQLException {
        Object val = rs.getObject(col);
        if (val instanceof Number n) {
            return n.doubleValue();
        }
        return null;
    }

    private static Integer getIntegerOrNull(java.sql.ResultSet rs, String col) throws java.sql.SQLException {
        Object val = rs.getObject(col);
        if (val instanceof Number n) {
            return n.intValue();
        }
        return null;
    }

    @Override
    public List<AutocompleteSuggestion> autocomplete(String query, String marketCode, int limit) {
        if (query == null || query.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String normalized = query.trim().toLowerCase();
        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("q", normalized);
        params.addValue("prefix", normalized + "%");
        params.addValue("contains", "%" + normalized + "%");
        params.addValue("limit", limit > 0 ? limit : 10);

        String sql = """
            -- 1. Brand Suggestions
            SELECT 
                b.name AS text,
                'BRAND' AS type,
                b.slug AS slug,
                'Brand (' || b.country_of_origin || ')' AS subtitle,
                CASE 
                    WHEN LOWER(b.name) = :q THEN 100.0
                    WHEN LOWER(b.name) LIKE :prefix THEN 85.0
                    ELSE similarity(b.name, :q) * 60.0
                END AS score,
                NULL AS category_code,
                '/brands/' || b.slug AS canonical_url
            FROM brands b
            WHERE b.is_active = true AND (
                LOWER(b.name) LIKE :contains 
                OR similarity(b.name, :q) > 0.25
            )

            UNION ALL

            -- 2. Model Suggestions
            SELECT 
                b.name || ' ' || m.name AS text,
                'MODEL' AS type,
                m.slug AS slug,
                c.name_en || ' • ' || COALESCE(m.segment_code, '') AS subtitle,
                CASE 
                    WHEN LOWER(b.name || ' ' || m.name) = :q THEN 95.0
                    WHEN LOWER(b.name || ' ' || m.name) LIKE :prefix THEN 80.0
                    WHEN LOWER(m.name) LIKE :prefix THEN 75.0
                    ELSE similarity(m.name, :q) * 55.0
                END AS score,
                c.code AS category_code,
                '/models/' || m.slug AS canonical_url
            FROM models m
            JOIN brands b ON m.brand_id = b.id
            JOIN mobility_categories c ON b.category_id = c.id
            WHERE m.is_active = true AND (
                LOWER(m.name) LIKE :contains 
                OR LOWER(b.name || ' ' || m.name) LIKE :contains
                OR similarity(m.name, :q) > 0.25
            )

            ORDER BY score DESC
            LIMIT :limit
        """;

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> new AutocompleteSuggestion(
            rs.getString("text"),
            rs.getString("type"),
            rs.getString("slug"),
            rs.getString("subtitle"),
            rs.getDouble("score"),
            rs.getString("category_code"),
            rs.getString("canonical_url")
        ));
    }

    @Override
    public SearchFacetDistribution computeFacets(SearchCriteria criteria) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        StringBuilder sql = new StringBuilder("""
            SELECT 
                c.code AS category_code,
                c.name_en AS category_name,
                b.slug AS brand_slug,
                b.name AS brand_name,
                p.body_style,
                COALESCE(pt.propulsion_type, 'UNKNOWN') AS propulsion_type,
                COALESCE(pt.drive_layout, 'UNKNOWN') AS transmission_type,
                ma.msrp_base_price AS price
            FROM mobility_products p
            JOIN generations g ON p.generation_id = g.id
            JOIN models m ON g.model_id = m.id
            JOIN brands b ON m.brand_id = b.id
            JOIN mobility_categories c ON b.category_id = c.id
            LEFT JOIN powertrain_configurations pt ON p.powertrain_config_id = pt.id
            LEFT JOIN market_availabilities ma ON ma.product_id = p.id
            LEFT JOIN markets mkt ON ma.market_id = mkt.id AND (mkt.code = :marketCode OR :marketCode IS NULL)
            WHERE p.is_active = true
        """);

        applySearchFilters(sql, params, criteria);

        Map<String, Long> categoryCounts = new HashMap<>();
        Map<String, String> categoryLabels = new HashMap<>();
        Map<String, Long> brandCounts = new HashMap<>();
        Map<String, String> brandLabels = new HashMap<>();
        Map<String, Long> bodyStyleCounts = new HashMap<>();
        Map<String, Long> propulsionCounts = new HashMap<>();
        Map<String, Long> transmissionCounts = new HashMap<>();
        final BigDecimal[] minPrice = {null};
        final BigDecimal[] maxPrice = {null};
        final long[] totalCount = {0};

        jdbcTemplate.query(sql.toString(), params, rs -> {
            totalCount[0]++;
            String catCode = rs.getString("category_code");
            if (catCode != null) {
                categoryCounts.put(catCode, categoryCounts.getOrDefault(catCode, 0L) + 1);
                categoryLabels.put(catCode, rs.getString("category_name"));
            }
            String bSlug = rs.getString("brand_slug");
            if (bSlug != null) {
                brandCounts.put(bSlug, brandCounts.getOrDefault(bSlug, 0L) + 1);
                brandLabels.put(bSlug, rs.getString("brand_name"));
            }
            String body = rs.getString("body_style");
            if (body != null) {
                bodyStyleCounts.put(body, bodyStyleCounts.getOrDefault(body, 0L) + 1);
            }
            String prop = rs.getString("propulsion_type");
            if (prop != null) {
                propulsionCounts.put(prop, propulsionCounts.getOrDefault(prop, 0L) + 1);
            }
            String trans = rs.getString("transmission_type");
            if (trans != null) {
                transmissionCounts.put(trans, transmissionCounts.getOrDefault(trans, 0L) + 1);
            }
            BigDecimal p = rs.getBigDecimal("price");
            if (p != null) {
                if (minPrice[0] == null || p.compareTo(minPrice[0]) < 0) minPrice[0] = p;
                if (maxPrice[0] == null || p.compareTo(maxPrice[0]) > 0) maxPrice[0] = p;
            }
        });

        List<FacetBucket> categories = categoryCounts.entrySet().stream()
            .map(e -> new FacetBucket(e.getKey(), categoryLabels.getOrDefault(e.getKey(), e.getKey()), e.getValue()))
            .sorted((a, b) -> Long.compare(b.count(), a.count()))
            .toList();

        List<FacetBucket> brands = brandCounts.entrySet().stream()
            .map(e -> new FacetBucket(e.getKey(), brandLabels.getOrDefault(e.getKey(), e.getKey()), e.getValue()))
            .sorted((a, b) -> Long.compare(b.count(), a.count()))
            .toList();

        List<FacetBucket> bodyStyles = bodyStyleCounts.entrySet().stream()
            .map(e -> new FacetBucket(e.getKey(), e.getKey(), e.getValue()))
            .sorted((a, b) -> Long.compare(b.count(), a.count()))
            .toList();

        List<FacetBucket> propulsions = propulsionCounts.entrySet().stream()
            .map(e -> new FacetBucket(e.getKey(), e.getKey(), e.getValue()))
            .sorted((a, b) -> Long.compare(b.count(), a.count()))
            .toList();

        List<FacetBucket> transmissions = transmissionCounts.entrySet().stream()
            .map(e -> new FacetBucket(e.getKey(), e.getKey(), e.getValue()))
            .sorted((a, b) -> Long.compare(b.count(), a.count()))
            .toList();

        return new SearchFacetDistribution(
            categories,
            brands,
            bodyStyles,
            propulsions,
            transmissions,
            minPrice[0],
            maxPrice[0],
            totalCount[0]
        );
    }

    private void applySearchFilters(StringBuilder sql, MapSqlParameterSource params, SearchCriteria criteria) {
        String marketCode = (criteria != null && criteria.marketCode() != null) ? criteria.marketCode() : "MAR";
        params.addValue("marketCode", marketCode);

        boolean hasQuery = criteria != null && criteria.query() != null && !criteria.query().trim().isEmpty();
        params.addValue("hasQuery", hasQuery);

        if (hasQuery) {
            String q = criteria.query().trim().toLowerCase();
            q = resolveSynonyms(q);

            params.addValue("normalizedQuery", q);
            params.addValue("prefixQuery", q + "%");
            params.addValue("containsQuery", "%" + q + "%");

            sql.append("""
                AND (
                    LOWER(b.name) LIKE :containsQuery
                    OR LOWER(m.name) LIKE :containsQuery
                    OR LOWER(p.variant_name) LIKE :containsQuery
                    OR LOWER(c.name_en) LIKE :containsQuery
                    OR LOWER(c.name_fr) LIKE :containsQuery
                    OR LOWER(c.name_ar) LIKE :containsQuery
                    OR similarity(b.name, :normalizedQuery) > 0.25
                    OR similarity(m.name, :normalizedQuery) > 0.25
                    OR similarity(p.variant_name, :normalizedQuery) > 0.25
                )
            """);
        } else {
            params.addValue("normalizedQuery", "");
            params.addValue("prefixQuery", "");
            params.addValue("containsQuery", "");
        }

        if (criteria != null) {
            if (criteria.categoryCode() != null && !criteria.categoryCode().isBlank()) {
                String cat = criteria.categoryCode().trim().toUpperCase();
                if ("CARS".equals(cat)) cat = "CAR";
                if ("MOTORCYCLES".equals(cat)) cat = "MOTORCYCLE";
                if ("COMMERCIAL_VANS".equals(cat)) cat = "COMMERCIAL_VAN";
                params.addValue("catCode", cat);
                sql.append(" AND c.code = :catCode");
            }
            if (criteria.brandSlugs() != null && !criteria.brandSlugs().isEmpty()) {
                params.addValue("brandSlugs", criteria.brandSlugs());
                sql.append(" AND b.slug IN (:brandSlugs)");
            }
            if (criteria.bodyStyles() != null && !criteria.bodyStyles().isEmpty()) {
                params.addValue("bodyStyles", criteria.bodyStyles());
                sql.append(" AND p.body_style IN (:bodyStyles)");
            }
            if (criteria.propulsionTypes() != null && !criteria.propulsionTypes().isEmpty()) {
                params.addValue("propulsionTypes", criteria.propulsionTypes());
                sql.append(" AND pt.propulsion_type IN (:propulsionTypes)");
            }
            if (criteria.minPrice() != null) {
                params.addValue("minPrice", criteria.minPrice());
                sql.append(" AND ma.msrp_base_price >= :minPrice");
            }
            if (criteria.maxPrice() != null) {
                params.addValue("maxPrice", criteria.maxPrice());
                sql.append(" AND ma.msrp_base_price <= :maxPrice");
            }
            if (criteria.minSeats() != null) {
                params.addValue("minSeats", criteria.minSeats());
                sql.append(" AND p.seat_count >= :minSeats");
            }
            if (criteria.minBootCapacityLiters() != null) {
                params.addValue("minBoot", criteria.minBootCapacityLiters());
                sql.append(" AND p.boot_capacity_liters >= :minBoot");
            }
            if (criteria.minCombinedPowerHp() != null) {
                params.addValue("minPower", criteria.minCombinedPowerHp());
                sql.append(" AND pt.combined_power_hp >= :minPower");
            }
        }
    }

    private String resolveSynonyms(String query) {
        Map<String, String> synonyms = Map.of(
            "تويوتا", "toyota",
            "راف 4", "rav4",
            "مرسيدس", "mercedes",
            "رينو", "renault",
            "بيجو", "peugeot",
            "داسيا", "dacia",
            "ياماها", "yamaha",
            "هوندا", "honda",
            "فورد", "ford"
        );

        String result = query;
        for (Map.Entry<String, String> entry : synonyms.entrySet()) {
            if (result.contains(entry.getKey())) {
                result = result.replace(entry.getKey(), entry.getValue());
            }
        }
        return result;
    }
}
