-- =============================================================================
-- V11__init_passport_garage_and_reviews_schema.sql
-- WANAIA Mobility Platform - Phase 4: Vehicle Passport, Garage, Expenses & Reviews
-- =============================================================================

-- 1. Vehicle Passports (Physical Vehicle Ledger - Non-Blockchain, Append-Oriented)
CREATE TABLE vehicle_passports (
    id                          BIGSERIAL PRIMARY KEY,
    public_id                   UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    vin_hash                    VARCHAR(64) NOT NULL UNIQUE, -- SHA-256 cryptographic hash of normalized VIN
    vin_masked                  VARCHAR(50) NOT NULL,        -- Masked representation e.g. JTDKN3DU*P0****28
    product_id                  BIGINT NOT NULL REFERENCES mobility_products(id),
    market_id                   BIGINT NOT NULL REFERENCES markets(id),
    model_year                  INT,
    first_registration_date     DATE,
    first_registration_country  VARCHAR(3) DEFAULT 'MAR',
    current_mileage_km          INT,
    last_mileage_recorded_at    TIMESTAMP WITH TIME ZONE,
    passport_trust_score        NUMERIC(5,2) DEFAULT 0.0,
    trust_confidence_level      NUMERIC(3,2) DEFAULT 0.50,
    trust_tier                  VARCHAR(50) NOT NULL DEFAULT 'UNVERIFIED', -- UNVERIFIED, BRONZE, SILVER, GOLD, PLATINUM
    has_mileage_rollback_anomaly BOOLEAN NOT NULL DEFAULT false,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_passports_public_id ON vehicle_passports(public_id);
CREATE INDEX idx_passports_vin_hash ON vehicle_passports(vin_hash);
CREATE INDEX idx_passports_product ON vehicle_passports(product_id);
CREATE INDEX idx_passports_market ON vehicle_passports(market_id);
CREATE INDEX idx_passports_trust_score ON vehicle_passports(passport_trust_score DESC);

-- 2. Passport Events (Immutable Append-Only Audit Trail)
CREATE TABLE passport_events (
    id                          BIGSERIAL PRIMARY KEY,
    passport_id                 BIGINT NOT NULL REFERENCES vehicle_passports(id) ON DELETE CASCADE,
    event_type                  VARCHAR(50) NOT NULL, -- REGISTRATION, SERVICE, INSPECTION, MILEAGE_RECORD, ACCIDENT, TITLE_TRANSFER, ANOMALY_RECORD
    event_date                  DATE NOT NULL,
    recorded_at                 TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    mileage_km                  INT,
    source_type                 VARCHAR(50) NOT NULL, -- DEALER_SERVICE, INSPECTION_CENTER, OWNER_DECLARED, SYSTEM_DETECTED, GOVERNMENT_REGISTRY
    verification_status         VARCHAR(50) NOT NULL DEFAULT 'UNVERIFIED', -- UNVERIFIED, VERIFIED, DISPUTED, SUPERSEDED
    visibility                  VARCHAR(50) NOT NULL DEFAULT 'PUBLIC',     -- PUBLIC, CONSENT_REQUIRED, OWNER_ONLY, SYSTEM_ONLY
    title                       VARCHAR(200) NOT NULL,
    description                 TEXT,
    actor_name                  VARCHAR(150),
    evidence_reference          VARCHAR(255),
    confidence_score            NUMERIC(3,2) NOT NULL DEFAULT 1.0,
    is_anomaly                  BOOLEAN NOT NULL DEFAULT false,
    anomaly_details             TEXT,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_passport_events_passport ON passport_events(passport_id, event_date DESC);
CREATE INDEX idx_passport_events_type ON passport_events(event_type);
CREATE INDEX idx_passport_events_visibility ON passport_events(visibility);

-- 3. Passport Documents (Privacy-Controlled Metadata Reference)
CREATE TABLE passport_documents (
    id                          BIGSERIAL PRIMARY KEY,
    passport_id                 BIGINT NOT NULL REFERENCES vehicle_passports(id) ON DELETE CASCADE,
    event_id                    BIGINT REFERENCES passport_events(id) ON DELETE SET NULL,
    document_type               VARCHAR(50) NOT NULL, -- INVOICE, TECHNICAL_CONTROL_CERTIFICATE, REGISTRATION_CARD, WARRANTY_RECORD, DAMAGE_REPORT
    privacy_level               VARCHAR(50) NOT NULL DEFAULT 'CONSENT_REQUIRED', -- PUBLIC, CONSENT_REQUIRED, OWNER_ONLY
    title                       VARCHAR(200) NOT NULL,
    file_reference              VARCHAR(500) NOT NULL, -- Internal storage reference (e.g. s3/vault key, not public URL)
    mime_type                   VARCHAR(100) NOT NULL DEFAULT 'application/pdf',
    file_size_bytes             BIGINT,
    sha256_hash                 VARCHAR(64) NOT NULL,
    uploader_user_id            BIGINT REFERENCES users(id),
    is_verified                 BOOLEAN NOT NULL DEFAULT false,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_passport_docs_passport ON passport_documents(passport_id);
CREATE INDEX idx_passport_docs_privacy ON passport_documents(privacy_level);

-- 4. Passport Access Consents (Revocable, Scoped, Time-Aware Sharing)
CREATE TABLE passport_access_consents (
    id                          BIGSERIAL PRIMARY KEY,
    passport_id                 BIGINT NOT NULL REFERENCES vehicle_passports(id) ON DELETE CASCADE,
    grantor_user_id             BIGINT NOT NULL REFERENCES users(id),
    grantee_user_id             BIGINT REFERENCES users(id),
    grantee_email               VARCHAR(150),
    consent_token               VARCHAR(64) NOT NULL UNIQUE,
    scope                       VARCHAR(50) NOT NULL DEFAULT 'FULL_HISTORY', -- FULL_HISTORY, MAINTENANCE_ONLY, TECHNICAL_INSPECTION_ONLY
    purpose                     VARCHAR(255),
    status                      VARCHAR(50) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, EXPIRED, REVOKED
    granted_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at                  TIMESTAMP WITH TIME ZONE,
    revoked_at                  TIMESTAMP WITH TIME ZONE,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_passport_consents_lookup ON passport_access_consents(passport_id, grantor_user_id, status);
CREATE INDEX idx_passport_consents_token ON passport_access_consents(consent_token);

-- 5. Garage Vehicles (User's Ownership Relationship with a Vehicle)
CREATE TABLE garage_vehicles (
    id                          BIGSERIAL PRIMARY KEY,
    uuid                        UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    user_id                     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    passport_id                 BIGINT REFERENCES vehicle_passports(id) ON DELETE SET NULL,
    product_id                  BIGINT NOT NULL REFERENCES mobility_products(id),
    custom_nickname             VARCHAR(100),
    license_plate_masked        VARCHAR(50),
    registration_year           INT NOT NULL,
    purchase_date               DATE,
    purchase_price              NUMERIC(12,2),
    purchase_mileage_km         INT,
    current_mileage_km          INT NOT NULL,
    ownership_status            VARCHAR(50) NOT NULL DEFAULT 'OWNED', -- OWNED, LEASED, SOLD, ARCHIVED
    is_primary_vehicle          BOOLEAN NOT NULL DEFAULT false,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_garage_vehicles_user ON garage_vehicles(user_id);
CREATE INDEX idx_garage_vehicles_passport ON garage_vehicles(passport_id);
CREATE INDEX idx_garage_vehicles_product ON garage_vehicles(product_id);

-- 6. Vehicle Expenses (Itemized Multi-Powertrain Ownership Cost Tracking)
CREATE TABLE vehicle_expenses (
    id                          BIGSERIAL PRIMARY KEY,
    garage_vehicle_id           BIGINT NOT NULL REFERENCES garage_vehicles(id) ON DELETE CASCADE,
    expense_type                VARCHAR(50) NOT NULL, -- FUEL, CHARGING, MAINTENANCE, REPAIR, INSURANCE, TAX, TYRES, PARKING_TOLL, OTHER
    expense_source              VARCHAR(50) NOT NULL DEFAULT 'USER_ENTERED', -- USER_ENTERED, RECEIPT_ATTACHED, VERIFIED_PARTNER, SYSTEM_CALCULATED
    expense_date                DATE NOT NULL,
    amount                      NUMERIC(12,2) NOT NULL,
    currency_code               VARCHAR(3) NOT NULL DEFAULT 'MAD',
    odometer_km                 INT,
    energy_quantity             NUMERIC(8,2), -- Liters for ICE/Hybrid, kWh for EV
    unit_price                  NUMERIC(8,3), -- Unit cost per liter / per kWh
    service_provider            VARCHAR(150),
    notes                       TEXT,
    receipt_document_id         BIGINT REFERENCES passport_documents(id) ON DELETE SET NULL,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_vehicle_expenses_vehicle ON vehicle_expenses(garage_vehicle_id, expense_date DESC);
CREATE INDEX idx_vehicle_expenses_type ON vehicle_expenses(expense_type);

-- 7. Product Reviews (Verified Owner Multi-Dimensional Community Intelligence)
CREATE TABLE product_reviews (
    id                          BIGSERIAL PRIMARY KEY,
    product_id                  BIGINT NOT NULL REFERENCES mobility_products(id) ON DELETE CASCADE,
    user_id                     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    garage_vehicle_id           BIGINT REFERENCES garage_vehicles(id) ON DELETE SET NULL,
    passport_id                 BIGINT REFERENCES vehicle_passports(id) ON DELETE SET NULL,
    verification_status         VARCHAR(50) NOT NULL DEFAULT 'UNVERIFIED', -- VERIFIED_OWNER, COMMUNITY_MEMBER, UNVERIFIED
    status                      VARCHAR(50) NOT NULL DEFAULT 'PUBLISHED',   -- DRAFT, PENDING_MODERATION, PUBLISHED, FLAGGED, REMOVED
    title                       VARCHAR(200) NOT NULL,
    headline                    VARCHAR(255),
    review_text                 TEXT NOT NULL,
    pros                        TEXT,
    cons                        TEXT,
    overall_rating              NUMERIC(3,1) NOT NULL, -- 1.0 to 10.0 scale
    reliability_rating          NUMERIC(3,1),
    comfort_rating              NUMERIC(3,1),
    performance_rating          NUMERIC(3,1),
    real_world_consumption_rating NUMERIC(3,1),
    reported_consumption_metric NUMERIC(5,2), -- L/100km or kWh/100km
    ownership_duration_months   INT,
    mileage_driven_km           INT,
    helpful_votes               INT NOT NULL DEFAULT 0,
    is_recommended              BOOLEAN NOT NULL DEFAULT true,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_reviews_product_status ON product_reviews(product_id, status);
CREATE INDEX idx_reviews_user ON product_reviews(user_id);
CREATE INDEX idx_reviews_verification ON product_reviews(verification_status);
