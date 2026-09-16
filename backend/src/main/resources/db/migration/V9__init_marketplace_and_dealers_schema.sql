-- =============================================================================
-- V9__init_marketplace_and_dealers_schema.sql
-- WANAIA Mobility Platform - Phase 3: Marketplace & Listing Intelligence Schema
-- =============================================================================

-- 1. Dealers Table
CREATE TABLE dealers (
    id                          BIGSERIAL PRIMARY KEY,
    name                        VARCHAR(200) NOT NULL,
    slug                        VARCHAR(200) UNIQUE NOT NULL,
    business_reg_number         VARCHAR(100),
    tax_id                      VARCHAR(100),
    city                        VARCHAR(100) NOT NULL,
    address                     VARCHAR(255),
    phone_public                VARCHAR(50),
    email_public                VARCHAR(100),
    website_url                 VARCHAR(255),
    logo_url                    VARCHAR(255),
    verification_level          VARCHAR(50) NOT NULL DEFAULT 'UNVERIFIED', -- UNVERIFIED, BASIC_VERIFIED, CERTIFIED_PARTNER
    is_active                   BOOLEAN NOT NULL DEFAULT true,
    rating                      NUMERIC(3,2) DEFAULT 0.0,
    review_count                INT DEFAULT 0,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_dealers_slug ON dealers(slug);
CREATE INDEX idx_dealers_city ON dealers(city);
CREATE INDEX idx_dealers_verification ON dealers(verification_level);

-- 2. Dealer Members Table (Users linked to Dealer Organization)
CREATE TABLE dealer_members (
    id                          BIGSERIAL PRIMARY KEY,
    dealer_id                   BIGINT NOT NULL REFERENCES dealers(id) ON DELETE CASCADE,
    user_id                     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role                        VARCHAR(50) NOT NULL DEFAULT 'DEALER_SALES', -- DEALER_ADMIN, DEALER_SALES
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_dealer_user UNIQUE (dealer_id, user_id)
);

CREATE INDEX idx_dealer_members_user ON dealer_members(user_id);
CREATE INDEX idx_dealer_members_dealer ON dealer_members(dealer_id);

-- 3. Marketplace Listings Aggregate Root Table
CREATE TABLE marketplace_listings (
    id                          BIGSERIAL PRIMARY KEY,
    uuid                        UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    title                       VARCHAR(255) NOT NULL,
    slug                        VARCHAR(255) UNIQUE NOT NULL,
    seller_id                   BIGINT NOT NULL REFERENCES users(id),
    seller_type                 VARCHAR(50) NOT NULL, -- PRIVATE_SELLER, DEALER, CERTIFIED_DEALER
    dealer_id                   BIGINT REFERENCES dealers(id),
    category_id                 BIGINT NOT NULL REFERENCES mobility_categories(id),
    product_id                  BIGINT NOT NULL REFERENCES mobility_products(id),
    market_id                   BIGINT NOT NULL REFERENCES markets(id),
    passport_id                 BIGINT, -- Optional privacy-controlled reference to Vehicle Passport
    status                      VARCHAR(50) NOT NULL DEFAULT 'DRAFT', -- DRAFT, PUBLISHED, PAUSED, SOLD, EXPIRED, REMOVED, REJECTED
    condition                   VARCHAR(50) NOT NULL, -- NEW, USED, CERTIFIED_PRE_OWNED
    asking_price                NUMERIC(12,2) NOT NULL,
    currency_code               VARCHAR(3) NOT NULL DEFAULT 'MAD',
    mileage_km                  INT,
    registration_year           INT,
    registration_month          INT,
    exterior_color              VARCHAR(50),
    interior_color              VARCHAR(50),
    vin_masked                  VARCHAR(50),
    vin_hash                    VARCHAR(64),
    city                        VARCHAR(100) NOT NULL,
    region                      VARCHAR(100),
    country_code                VARCHAR(3) NOT NULL DEFAULT 'MAR',
    description                 TEXT,
    is_certified                BOOLEAN NOT NULL DEFAULT false,
    listing_quality_score       NUMERIC(5,2) DEFAULT 0.0,
    deal_score                  NUMERIC(5,2),
    deal_rating                 VARCHAR(50), -- GREAT_DEAL, GOOD_DEAL, FAIR_DEAL, OVERPRICED, INSUFFICIENT_DATA
    published_at                TIMESTAMP WITH TIME ZONE,
    expires_at                  TIMESTAMP WITH TIME ZONE,
    last_verified_at            TIMESTAMP WITH TIME ZONE,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_listings_status ON marketplace_listings(status);
CREATE INDEX idx_listings_market_status ON marketplace_listings(market_id, status);
CREATE INDEX idx_listings_category_status ON marketplace_listings(category_id, status);
CREATE INDEX idx_listings_product_status ON marketplace_listings(product_id, status);
CREATE INDEX idx_listings_seller ON marketplace_listings(seller_id);
CREATE INDEX idx_listings_dealer ON marketplace_listings(dealer_id);
CREATE INDEX idx_listings_price ON marketplace_listings(asking_price);
CREATE INDEX idx_listings_mileage ON marketplace_listings(mileage_km);
CREATE INDEX idx_listings_year ON marketplace_listings(registration_year);
CREATE INDEX idx_listings_city ON marketplace_listings(city);
CREATE INDEX idx_listings_published_at ON marketplace_listings(published_at DESC);
CREATE INDEX idx_listings_quality_score ON marketplace_listings(listing_quality_score DESC);

-- Trigram Index for listing title searches
CREATE INDEX idx_listings_title_trgm ON marketplace_listings USING GIN (title gin_trgm_ops);

-- 4. Listing Photos Table
CREATE TABLE listing_photos (
    id                          BIGSERIAL PRIMARY KEY,
    listing_id                  BIGINT NOT NULL REFERENCES marketplace_listings(id) ON DELETE CASCADE,
    photo_url                   VARCHAR(500) NOT NULL,
    thumbnail_url               VARCHAR(500),
    caption                     VARCHAR(255),
    display_order               INT NOT NULL DEFAULT 0,
    is_primary                  BOOLEAN NOT NULL DEFAULT false,
    is_verified                 BOOLEAN NOT NULL DEFAULT false,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_listing_photos_listing ON listing_photos(listing_id, display_order);

-- 5. Immutable Price History Events Table
CREATE TABLE listing_price_history (
    id                          BIGSERIAL PRIMARY KEY,
    listing_id                  BIGINT NOT NULL REFERENCES marketplace_listings(id) ON DELETE CASCADE,
    price                       NUMERIC(12,2) NOT NULL,
    currency_code               VARCHAR(3) NOT NULL,
    change_reason               VARCHAR(100) NOT NULL, -- INITIAL_LISTING, PRICE_REDUCTION, PRICE_INCREASE, PROMOTIONAL_DISCOUNT
    recorded_by_user_id         BIGINT NOT NULL REFERENCES users(id),
    recorded_at                 TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_price_history_listing ON listing_price_history(listing_id, recorded_at DESC);

-- 6. Listing Provenance & Trust Records Table
CREATE TABLE listing_provenance_records (
    id                          BIGSERIAL PRIMARY KEY,
    listing_id                  BIGINT NOT NULL REFERENCES marketplace_listings(id) ON DELETE CASCADE,
    field_name                  VARCHAR(100) NOT NULL, -- ASKING_PRICE, MILEAGE, REGISTRATION_YEAR, CONDITION, VIN, SPECIFICATIONS
    provenance_source           VARCHAR(50) NOT NULL, -- SELLER_DECLARED, DEALER_VERIFIED, INSPECTION_VERIFIED, SYSTEM_CALCULATED, CATALOG_GROUNDED
    verification_status         VARCHAR(50) NOT NULL DEFAULT 'UNVERIFIED', -- UNVERIFIED, VERIFIED, INFERRED, THIRD_PARTY_AUDITED
    confidence_score            NUMERIC(3,2) NOT NULL DEFAULT 1.0,
    evidence_notes              VARCHAR(255),
    recorded_at                 TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_listing_provenance_listing ON listing_provenance_records(listing_id);
