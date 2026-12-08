-- =============================================================================
-- V12__seed_passport_and_reviews_demo_data.sql
-- WANAIA Mobility Platform - Phase 4 Demo Data (SYNTHETIC / DEMO DATA)
-- =============================================================================

-- 1. Demo Vehicle Passports
-- 1.1 Toyota RAV4 Hybrid (Gold Tier, complete history)
INSERT INTO vehicle_passports (
    id, public_id, vin_hash, vin_masked, product_id, market_id, model_year,
    first_registration_date, first_registration_country, current_mileage_km, last_mileage_recorded_at,
    passport_trust_score, trust_confidence_level, trust_tier, has_mileage_rollback_anomaly, created_at, updated_at
) VALUES (
    1,
    'a1000000-0000-0000-0000-000000000001'::uuid,
    'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855', -- Demo hash
    'JTDKN3DU*P0****28',
    1, -- Toyota RAV4
    1, -- MAR
    2022,
    '2022-04-15',
    'MAR',
    48500,
    CURRENT_TIMESTAMP - INTERVAL '15 days',
    92.50,
    0.95,
    'GOLD',
    false,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);

-- 1.2 Peugeot 208 GT Line (Silver Tier)
INSERT INTO vehicle_passports (
    id, public_id, vin_hash, vin_masked, product_id, market_id, model_year,
    first_registration_date, first_registration_country, current_mileage_km, last_mileage_recorded_at,
    passport_trust_score, trust_confidence_level, trust_tier, has_mileage_rollback_anomaly, created_at, updated_at
) VALUES (
    2,
    'a1000000-0000-0000-0000-000000000002'::uuid,
    '8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918',
    'VF3UPHNSS*P0****42',
    7, -- Peugeot 208
    1, -- MAR
    2023,
    '2023-03-20',
    'MAR',
    22000,
    CURRENT_TIMESTAMP - INTERVAL '30 days',
    78.00,
    0.85,
    'SILVER',
    false,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);

-- 2. Demo Passport Events for RAV4 (Append-Only Event Ledger)
INSERT INTO passport_events (
    id, passport_id, event_type, event_date, recorded_at, mileage_km, source_type,
    verification_status, visibility, title, description, actor_name, evidence_reference,
    confidence_score, is_anomaly, created_at, updated_at
) VALUES
(1, 1, 'REGISTRATION', '2022-04-15', CURRENT_TIMESTAMP - INTERVAL '4 years', 0, 'GOVERNMENT_REGISTRY', 'VERIFIED', 'PUBLIC', 'Première Immatriculation au Maroc', 'Immatriculation véhicule neuf série WW puis définitive.', 'Centre Immatriculation Casablanca', 'DOC-REG-2022-001', 1.0, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 1, 'SERVICE', '2022-10-18', CURRENT_TIMESTAMP - INTERVAL '3 years 6 months', 10200, 'DEALER_SERVICE', 'VERIFIED', 'PUBLIC', 'Entretien 10 000 km', 'Vidange moteur synthétique 0W16, remplacement filtre huile et contrôles de sécurité hybride.', 'Toyota Du Maroc Casablanca', 'INV-TOY-2022-8821', 1.0, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(3, 1, 'SERVICE', '2023-05-12', CURRENT_TIMESTAMP - INTERVAL '3 years', 20500, 'DEALER_SERVICE', 'VERIFIED', 'PUBLIC', 'Entretien 20 000 km', 'Vidange, filtre à huile, filtre habitacle, bilan de santé batterie hybride conforme.', 'Toyota Du Maroc Casablanca', 'INV-TOY-2023-1140', 1.0, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(4, 1, 'SERVICE', '2024-01-20', CURRENT_TIMESTAMP - INTERVAL '2 years', 31200, 'DEALER_SERVICE', 'VERIFIED', 'PUBLIC', 'Entretien 30 000 km', 'Entretien majeur, purge liquide de frein, vérification transmission AWD.', 'Toyota Du Maroc Casablanca', 'INV-TOY-2024-4512', 1.0, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(5, 1, 'SERVICE', '2024-11-05', CURRENT_TIMESTAMP - INTERVAL '1 year', 42000, 'DEALER_SERVICE', 'VERIFIED', 'PUBLIC', 'Entretien 40 000 km & Plaquettes', 'Remplacement plaquettes de frein avant et filtre à air moteur.', 'Toyota Du Maroc Casablanca', 'INV-TOY-2024-9014', 1.0, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(6, 1, 'MILEAGE_RECORD', '2026-02-15', CURRENT_TIMESTAMP - INTERVAL '15 days', 48500, 'OWNER_DECLARED', 'VERIFIED', 'PUBLIC', 'Relevé kilométrique régulier', 'Contrôle périodique lors du passage atelier.', 'WANAIA Verified Partner', 'LOG-MIL-2026-004', 0.95, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 3. Demo Passport Documents (Metadata)
INSERT INTO passport_documents (
    id, passport_id, event_id, document_type, privacy_level, title,
    file_reference, mime_type, file_size_bytes, sha256_hash, uploader_user_id, is_verified, created_at, updated_at
) VALUES
(1, 1, 1, 'REGISTRATION_CARD', 'CONSENT_REQUIRED', 'Carte Grise Définitive (Masquée)', 'vault/passports/rav4_carte_grise.pdf', 'application/pdf', 145000, 'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855', 1, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 1, 5, 'INVOICE', 'CONSENT_REQUIRED', 'Facture Entretien 40 000 km Toyota', 'vault/passports/facture_toyota_40k.pdf', 'application/pdf', 280000, 'f2ca1bb6c7e907d06dafe4687e579fce76b37e4e93b7605022da52e6ccc26fd2', 1, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 4. Demo Garage Vehicles
INSERT INTO garage_vehicles (
    id, uuid, user_id, passport_id, product_id, custom_nickname, license_plate_masked,
    registration_year, purchase_date, purchase_price, purchase_mileage_km, current_mileage_km,
    ownership_status, is_primary_vehicle, created_at, updated_at
) VALUES
(1, 'b1000000-0000-0000-0000-000000000001'::uuid, 1, 1, 1, 'Mon RAV4 Hybride', '12345|A|6', 2022, '2022-04-15', 415000.00, 0, 48500, 'OWNED', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 'b1000000-0000-0000-0000-000000000002'::uuid, 2, 2, 7, '208 GT Ville', '98765|B|1', 2023, '2023-03-20', 210000.00, 5000, 22000, 'OWNED', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 5. Demo Vehicle Expenses for User 1's RAV4
INSERT INTO vehicle_expenses (
    id, garage_vehicle_id, expense_type, expense_source, expense_date, amount,
    currency_code, odometer_km, energy_quantity, unit_price, service_provider, notes, created_at, updated_at
) VALUES
(1, 1, 'FUEL', 'USER_ENTERED', '2026-01-10', 650.00, 'MAD', 46500, 45.00, 14.44, 'Afriquia Maarif', 'Plein Sans Plomb 95', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 1, 'FUEL', 'USER_ENTERED', '2026-02-01', 680.00, 'MAD', 47450, 47.00, 14.46, 'TotalEnergies Oasis', 'Plein Sans Plomb 95', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(3, 1, 'MAINTENANCE', 'RECEIPT_ATTACHED', '2026-02-15', 1850.00, 'MAD', 48500, NULL, NULL, 'Toyota Du Maroc', 'Vidange 0W16 + filtres et check-up hybride', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(4, 1, 'TAX', 'USER_ENTERED', '2026-01-25', 1500.00, 'MAD', 47100, NULL, NULL, 'DGI Maroc', 'Vignette automobile annuelle 2026 (9 CV Hybride)', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(5, 1, 'INSURANCE', 'USER_ENTERED', '2026-01-15', 7200.00, 'MAD', 46800, NULL, NULL, 'Wafa Assurance', 'Assurance Tous Risques annuelle', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 6. Demo Product Reviews (Verified Owner Reviews)
INSERT INTO product_reviews (
    id, product_id, user_id, garage_vehicle_id, passport_id, verification_status, status,
    title, headline, review_text, pros, cons, overall_rating, reliability_rating, comfort_rating,
    performance_rating, real_world_consumption_rating, reported_consumption_metric,
    ownership_duration_months, mileage_driven_km, helpful_votes, is_recommended, created_at, updated_at
) VALUES
(1, 1, 1, 1, 1, 'VERIFIED_OWNER', 'PUBLISHED',
 'Excellent SUV hybride pour la famille et les longs trajets',
 'Après 48 000 km au Maroc, fiabilité exemplaire et consommation très mesurée.',
 'Propriétaire depuis près de 4 ans à Casablanca. Véhicule extrêmement doux en ville grâce au système hybride Toyota. Consommation réelle autour de 5.4 L/100km en mixte. Espace à bord très généreux et coffre suffisant pour les voyages familiaux.',
 'Sobriété remarquable, transmission e-CVT ultra douce en ville, fiabilité irréprochable, excellente valeur de revente.',
 'Insonorisation lors des fortes accélérations sur autoroute, système multimédia basique par rapport aux standards 2024.',
 9.2, 9.8, 8.8, 8.5, 9.4, 5.40, 46, 48500, 14, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 7, 2, 2, 2, 'VERIFIED_OWNER', 'PUBLISHED',
 'Citadine polyvalente avec un look très réussi',
 'Idéale en ville mais consommation à surveiller en conduite dynamique.',
 'La Peugeot 208 GT Line est très agréable à conduire au quotidien. Le i-Cockpit est moderne et la tenue de route est excellente. En ville la consommation tourne autour de 6.8 L/100km.',
 'Design valorisant, équipement complet, châssis précis et dynamique.',
 'Places arrière un peu étriquées, suspension ferme sur chaussée dégradée.',
 8.4, 8.2, 8.0, 8.6, 7.8, 6.80, 24, 22000, 8, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Sync sequence counters
SELECT setval('vehicle_passports_id_seq', (SELECT MAX(id) FROM vehicle_passports));
SELECT setval('passport_events_id_seq', (SELECT MAX(id) FROM passport_events));
SELECT setval('passport_documents_id_seq', (SELECT MAX(id) FROM passport_documents));
SELECT setval('garage_vehicles_id_seq', (SELECT MAX(id) FROM garage_vehicles));
SELECT setval('vehicle_expenses_id_seq', (SELECT MAX(id) FROM vehicle_expenses));
SELECT setval('product_reviews_id_seq', (SELECT MAX(id) FROM product_reviews));
