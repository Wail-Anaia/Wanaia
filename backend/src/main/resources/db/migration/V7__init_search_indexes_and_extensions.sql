-- ============================================================================
-- WANAIA — Flyway Migration V7: Search Indexes, Trigram & Multilingual Foundations
-- ============================================================================

-- 1. Enable pg_trgm for fuzzy matching and typo tolerance
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE EXTENSION IF NOT EXISTS unaccent;

-- 2. Trigram Indexes for Brand, Model, Variant, and Category Search
CREATE INDEX IF NOT EXISTS idx_brands_name_trgm 
    ON brands USING gin (name gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_models_name_trgm 
    ON models USING gin (name gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_mobility_products_variant_trgm 
    ON mobility_products USING gin (variant_name gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_mobility_products_slug_trgm 
    ON mobility_products USING gin (slug gin_trgm_ops);

-- 3. Composite and Filtering Indexes for Fast Faceted Search
CREATE INDEX IF NOT EXISTS idx_mobility_products_body_active 
    ON mobility_products (body_style, is_active);

CREATE INDEX IF NOT EXISTS idx_mobility_products_seats_boot 
    ON mobility_products (seat_count, boot_capacity_liters);

CREATE INDEX IF NOT EXISTS idx_market_avail_pricing 
    ON market_availabilities (market_id, is_orderable, msrp_base_price);

CREATE INDEX IF NOT EXISTS idx_powertrains_propulsion_power 
    ON powertrain_configurations (propulsion_type, combined_power_hp);
