# WANAIA — Database Architecture & Conceptual Entity Model

## Relational Schema, Entities, and Cardinalities

---

## 1. Complete Conceptual Entity Model & Cardinalities

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           ENTITY RELATIONSHIP MAP                           │
└─────────────────────────────────────────────────────────────────────────────┘

 MobilityCategory (1) ───< (N) Brand
 Brand (1) ──────────────< (N) Model
 Model (1) ──────────────< (N) Generation
 Generation (1) ─────────< (N) MobilityProduct
 MobilityProduct (N) ─── (1) PowertrainConfiguration
 
 PowertrainConfiguration (1) ───< (N) EngineMapping ───> (1) Engine
 PowertrainConfiguration (1) ───< (N) MotorMapping ────> (1) ElectricMotor
 PowertrainConfiguration (1) ───o (1) Battery
 PowertrainConfiguration (1) ───o (1) Transmission
 
 MobilityProduct (1) ────< (N) MarketAvailability
 Market (1) ─────────────< (N) MarketAvailability
 ModelYear (1) ──────────< (N) MarketAvailability
 
 MarketAvailability (1) ─o (N) MarketplaceListing
 User (1) ───────────────< (N) MarketplaceListing
 Dealer (1) ─────────────< (N) MarketplaceListing
 MarketplaceListing (1) ─< (N) ListingImage
 
 User (1) ───────────────o (1) MobilityProfile
 User (1) ───────────────< (N) GarageVehicle
 MobilityProduct (1) ────< (N) Review
 User (1) ───────────────< (N) Review
 
 ScoreResult (1) ───────── (1) ScoreInputSnapshot
 ScoreResult (1) ────────< (N) ScoreExplanationItem
 RecommendationTrace (N) ─> (1) MobilityProfile
 
 DataSource (1) ─────────< (N) AttributeProvenance
```

---

## 2. Entity Specifications & Field Dictionary

### 2.1 Taxonomy & Mobility Catalog Aggregate
1. **`MobilityCategory`**: `id` (PK), `code` (Unique: `CAR`, `MOTORCYCLE`, `SCOOTER`, `COMMERCIAL_VAN`, `TRUCK`, `E_BIKE`), `name_translations` (JSONB), `icon_url`, `display_order`, `is_active`.
2. **`Brand`**: `id` (PK), `category_id` (FK), `name`, `slug` (Unique per category), `logo_url`, `country_of_origin`, `founded_year`, `is_active`. *(Cardinality: Category 1:N Brands)*.
3. **`Model`**: `id` (PK), `brand_id` (FK), `name`, `slug` (Unique per brand), `segment_code` (e.g. `B_SUV`, `COMPACT`), `is_active`. *(Cardinality: Brand 1:N Models)*.
4. **`Generation`**: `id` (PK), `model_id` (FK), `name`, `slug`, `internal_platform_code` (e.g. `XA50`), `start_year`, `end_year`, `hero_image_url`, `is_current`. *(Cardinality: Model 1:N Generations)*.
5. **`MobilityProduct`**: `id` (PK), `generation_id` (FK), `variant_name`, `slug`, `body_style`, `powertrain_config_id` (FK), `curb_weight_kg`, `wheelbase_mm`, `length_mm`, `width_mm`, `height_mm`, `boot_capacity_liters`, `safety_rating_ncap`, `is_active`. *(Cardinality: Generation 1:N Products)*.

### 2.2 Powertrain & Energy System Aggregate
6. **`PowertrainConfiguration`**: `id` (PK), `code`, `propulsion_type` (`ICE`, `MHEV`, `HEV`, `PHEV`, `BEV`, `FCEV`), `transmission_id` (FK), `battery_id` (FK, Nullable), `drive_layout` (`FWD`, `RWD`, `AWD`, `4WD`), `combined_power_hp`, `combined_power_kw`, `combined_torque_nm`, `acceleration_0_100_s`, `top_speed_kmh`, `wltp_consumption_metric`, `wltp_co2_gkm`.
7. **`Engine`**: `id` (PK), `engine_code`, `fuel_type` (`PETROL`, `DIESEL`), `displacement_cc`, `cylinders`, `valves_per_cylinder`, `aspiration` (`NATURALLY_ASPIRATED`, `TURBOCHARGED`, `SUPERCHARGED`), `power_hp`, `torque_nm`.
8. **`ElectricMotor`**: `id` (PK), `motor_type` (`PERMANENT_MAGNET_SYNC`, `INDUCTION`), `position` (`FRONT_AXLE`, `REAR_AXLE`, `HUB`), `power_kw`, `torque_nm`, `max_rpm`.
9. **`Battery`**: `id` (PK), `chemistry` (`NMC`, `LFP`, `SOLID_STATE`), `gross_capacity_kwh`, `usable_capacity_kwh`, `nominal_voltage`, `max_dc_charge_kw`, `max_ac_charge_kw`, `charge_time_10_80_min`, `thermal_management` (`LIQUID_COOLED`, `AIR_COOLED`).
10. **`Transmission`**: `id` (PK), `transmission_type` (`MANUAL`, `TORQUE_CONVERTER_AUTO`, `DUAL_CLUTCH`, `CVT`, `SINGLE_SPEED_REDUCER`), `gear_count`.

### 2.3 Market Localization Aggregate
11. **`Market`**: `id` (PK), `code` (Unique: `MAR`, `FRA`, `ARE`), `name`, `currency_code` (`MAD`, `EUR`, `AED`), `default_locale` (`fr-MA`, `ar-MA`).
12. **`Country`**: `id` (PK), `iso_code_2` (`MA`, `FR`), `iso_code_3` (`MAR`, `FRA`), `name`, `currency_symbol`, `dialing_code`.
13. **`ModelYear`**: `id` (PK), `year` (Integer).
14. **`MarketAvailability`**: `id` (PK), `product_id` (FK), `market_id` (FK), `model_year_id` (FK), `local_trim_name` (e.g. `Dynamic+`), `msrp_base_price`, `currency_code`, `fiscal_horsepower_cv`, `annual_vignette_tax`, `warranty_years`, `warranty_km`, `is_orderable`, `effective_date`. *(Unique Constraint on product_id + market_id + model_year_id)*.

### 2.4 Marketplace Listings & Dealer Intelligence Aggregate (Flyway V9 & V10)
15. **`User`**: `id` (PK), `uuid`, `email`, `phone`, `password_hash`, `role`, `status`, `locale`, `country_code`, `created_at`, `updated_at`, `deleted_at`.
16. **`Dealer`**: `id` (PK), `name`, `slug` (Unique), `business_reg_number`, `tax_id`, `city`, `address`, `phone_public`, `email_public`, `website_url`, `logo_url`, `verification_level` (`UNVERIFIED`, `BASIC_VERIFIED`, `CERTIFIED_PARTNER`), `is_active`, `rating`, `review_count`, `created_at`, `updated_at`.
17. **`DealerMember`**: `id` (PK), `dealer_id` (FK), `user_id` (FK), `role` (`DEALER_ADMIN`, `DEALER_SALES`), `created_at`, `updated_at`. *(Unique constraint on dealer_id + user_id)*.
18. **`MarketplaceListing`**: `id` (PK), `uuid` (Unique), `title`, `slug` (Unique), `seller_id` (FK), `seller_type` (`PRIVATE_SELLER`, `DEALER`, `CERTIFIED_DEALER`), `dealer_id` (FK, Nullable), `category_id` (FK), `product_id` (FK), `market_id` (FK), `passport_id` (Nullable), `status` (`DRAFT`, `PUBLISHED`, `PAUSED`, `SOLD`, `EXPIRED`, `REMOVED`, `REJECTED`), `condition` (`NEW`, `USED`, `CERTIFIED_PRE_OWNED`), `asking_price`, `currency_code`, `mileage_km`, `registration_year`, `registration_month`, `exterior_color`, `interior_color`, `vin_masked`, `vin_hash`, `city`, `region`, `country_code`, `description`, `is_certified`, `listing_quality_score` (0–100), `deal_score` (0–100), `deal_rating` (`GREAT_DEAL`, `GOOD_DEAL`, `FAIR_DEAL`, `OVERPRICED`, `INSUFFICIENT_DATA`), `published_at`, `expires_at`, `last_verified_at`, `created_at`, `updated_at`.
19. **`ListingPhoto`**: `id` (PK), `listing_id` (FK), `photo_url`, `thumbnail_url`, `caption`, `display_order`, `is_primary`, `is_verified`, `created_at`, `updated_at`.
20. **`ListingPriceHistory`**: `id` (PK), `listing_id` (FK), `price`, `currency_code`, `change_reason` (`INITIAL_LISTING`, `PRICE_REDUCTION`, `PRICE_INCREASE`, `PROMOTIONAL_DISCOUNT`), `recorded_by_user_id` (FK), `recorded_at`, `created_at`, `updated_at`.
21. **`ListingProvenanceRecord`**: `id` (PK), `listing_id` (FK), `field_name` (`ASKING_PRICE`, `MILEAGE`, `REGISTRATION_YEAR`, `CONDITION`, `VIN`, `SPECIFICATIONS`), `provenance_source` (`SELLER_DECLARED`, `DEALER_VERIFIED`, `INSPECTION_VERIFIED`, `SYSTEM_CALCULATED`, `CATALOG_GROUNDED`), `verification_status` (`UNVERIFIED`, `VERIFIED`, `INFERRED`, `THIRD_PARTY_AUDITED`), `confidence_score` (0.00–1.00), `evidence_notes`, `recorded_at`, `created_at`, `updated_at`.

### 2.5 Vehicle Passport & Audit Trail Aggregate (Flyway V11 & V12)
22. **`VehiclePassport`** (`vehicle_passports`): `id` (PK), `public_id` (UUID, Unique), `vin_hash` (VARCHAR 64, Unique), `vin_masked` (VARCHAR 50), `product_id` (FK), `market_id` (FK), `model_year`, `first_registration_date`, `first_registration_country`, `current_mileage_km`, `last_mileage_recorded_at`, `passport_trust_score` (0–100), `trust_confidence_level`, `trust_tier` (`UNVERIFIED`, `BRONZE`, `SILVER`, `GOLD`, `PLATINUM`), `has_mileage_rollback_anomaly`, `created_at`, `updated_at`.
23. **`PassportEvent`** (`passport_events`): `id` (PK), `passport_id` (FK), `event_type` (`REGISTRATION`, `SERVICE`, `INSPECTION`, `MILEAGE_RECORD`, `ACCIDENT`, `TITLE_TRANSFER`, `ANOMALY_RECORD`), `event_date`, `recorded_at`, `mileage_km`, `source_type` (`DEALER_SERVICE`, `INSPECTION_CENTER`, `OWNER_DECLARED`, `SYSTEM_DETECTED`, `GOVERNMENT_REGISTRY`), `verification_status` (`UNVERIFIED`, `VERIFIED`, `DISPUTED`, `SUPERSEDED`), `visibility` (`PUBLIC`, `CONSENT_REQUIRED`, `OWNER_ONLY`, `SYSTEM_ONLY`), `title`, `description`, `actor_name`, `evidence_reference`, `confidence_score`, `is_anomaly`, `anomaly_details`, `created_at`, `updated_at`.
24. **`PassportDocument`** (`passport_documents`): `id` (PK), `passport_id` (FK), `event_id` (FK, Nullable), `document_type` (`INVOICE`, `TECHNICAL_CONTROL_CERTIFICATE`, `REGISTRATION_CARD`, `WARRANTY_RECORD`, `DAMAGE_REPORT`), `privacy_level` (`PUBLIC`, `CONSENT_REQUIRED`, `OWNER_ONLY`), `title`, `file_reference`, `mime_type`, `file_size_bytes`, `sha256_hash` (VARCHAR 64), `uploader_user_id` (FK), `is_verified`, `created_at`, `updated_at`.
25. **`PassportAccessConsent`** (`passport_access_consents`): `id` (PK), `passport_id` (FK), `grantor_user_id` (FK), `grantee_user_id` (FK, Nullable), `grantee_email`, `consent_token` (VARCHAR 64, Unique), `scope` (`FULL_HISTORY`, `MAINTENANCE_ONLY`, `TECHNICAL_INSPECTION_ONLY`), `purpose`, `status` (`ACTIVE`, `EXPIRED`, `REVOKED`), `granted_at`, `expires_at`, `revoked_at`, `created_at`, `updated_at`.

### 2.6 Profile, Garage, & Verified Community Reviews (Flyway V11 & V12)
26. **`MobilityProfile`**: `id` (PK), `user_id` (FK, Unique), `country_code`, `city`, `preferred_currency`, `budget_min`, `budget_max`, `max_monthly_payment`, `condition_preference`, `ownership_horizon_years`, `daily_mileage_km`, `annual_mileage_km`, `city_driving_pct`, `highway_driving_pct`, `primary_usage`, `typical_passenger_count`, `isofix_seats_required`, `has_home_charging`, `has_work_charging`, `parking_type`, `rough_road_needs`, priority fields.
27. **`GarageVehicle`** (`garage_vehicles`): `id` (PK), `uuid` (UUID, Unique), `user_id` (FK), `passport_id` (FK, Nullable), `product_id` (FK), `custom_nickname`, `license_plate_masked`, `registration_year`, `purchase_date`, `purchase_price`, `purchase_mileage_km`, `current_mileage_km`, `ownership_status` (`OWNED`, `LEASED`, `SOLD`, `ARCHIVED`), `is_primary_vehicle`, `created_at`, `updated_at`.
28. **`VehicleExpense`** (`vehicle_expenses`): `id` (PK), `garage_vehicle_id` (FK), `expense_type` (`FUEL`, `CHARGING`, `MAINTENANCE`, `REPAIR`, `INSURANCE`, `TAX`, `TYRES`, `PARKING_TOLL`, `OTHER`), `expense_source` (`USER_ENTERED`, `RECEIPT_ATTACHED`, `VERIFIED_PARTNER`, `SYSTEM_CALCULATED`), `expense_date`, `amount`, `currency_code`, `odometer_km`, `energy_quantity`, `unit_price`, `service_provider`, `notes`, `receipt_document_id` (FK, Nullable), `created_at`, `updated_at`.
29. **`ProductReview`** (`product_reviews`): `id` (PK), `product_id` (FK), `user_id` (FK), `garage_vehicle_id` (FK, Nullable), `passport_id` (FK, Nullable), `verification_status` (`VERIFIED_OWNER`, `COMMUNITY_MEMBER`, `UNVERIFIED`), `status` (`DRAFT`, `PENDING_MODERATION`, `PUBLISHED`, `FLAGGED`, `REMOVED`), `title`, `headline`, `review_text`, `pros`, `cons`, `overall_rating` (NUMERIC 3,1), `reliability_rating`, `comfort_rating`, `performance_rating`, `real_world_consumption_rating`, `reported_consumption_metric`, `ownership_duration_months`, `mileage_driven_km`, `helpful_votes`, `is_recommended`, `created_at`, `updated_at`.

### 2.7 Decision Engine, Reconstructability, & Provenance
30. **`ScoreInputSnapshot`**: `id` (PK), `snapshot_hash` (SHA-256), `raw_payload_json` (JSONB), `created_at`.
31. **`ScoreResult`**: `id` (PK), `entity_type`, `entity_id`, `score_type` (`GLOBAL_WANAIA`, `PERSONAL_FIT`, `DEAL_SCORE`), `algorithm_version`, `score_value` (Decimal 0–100), `rating_class`, `confidence` (0.00–1.00), `input_snapshot_id` (FK), `dimension_breakdown` (JSONB), `calculated_at`.
32. **`ScoreExplanationItem`**: `id` (PK), `score_result_id` (FK), `type` (`PRO`, `CON`, `WARNING`), `category`, `code`, `message_template`, `parameters` (JSONB), `provenance_ref`.
33. **`RecommendationTrace`**: `id` (PK), `user_id` (FK), `market_code`, `algorithm_version`, `profile_snapshot_json` (JSONB), `candidate_product_ids` (BIGINT[]), `ranked_product_ids` (BIGINT[]), `score_map` (JSONB), `explanations_map` (JSONB), `generated_at`.
34. **`DataSource`**: `id` (PK), `code`, `name`, `source_type` (`MANUFACTURER`, `REGULATOR`, `INDEPENDENT_TEST`, `DEALER`, `COMMUNITY`), `trust_tier`, `created_at`.
35. **`AttributeProvenance`**: `id` (PK), `entity_type`, `entity_id`, `attribute_name`, `epistemic_type` (`FACT`, `OBSERVATION`, `CALCULATION`, `INTELLIGENCE`, `EDITORIAL_OPINION`), `source_id` (FK), `source_reference`, `collected_at`, `valid_from`, `valid_to`, `market_code`, `verification_status`, `confidence_level`.

---

*This conceptual database model satisfies all DDD isolation requirements, supports all modern propulsion architectures, and guarantees total auditability.*
