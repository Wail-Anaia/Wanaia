-- =============================================================================
-- V10__seed_marketplace_demo_data.sql
-- WANAIA Mobility Platform - Phase 3: Marketplace Demo Seed Dataset
-- CLASSIFICATION: DEMO / SYNTHETIC MARKETPLACE DATA (NOT VERIFIED FIELD OBSERVED)
-- =============================================================================

-- 1. Insert Demo Users (Seller & Dealer Accounts)
INSERT INTO users (id, uuid, email, phone, password_hash, first_name, last_name, display_name, role, status, email_verified, phone_verified, locale, country_code)
VALUES
    (1, '11111111-1111-1111-1111-111111111111', 'seller.youssef@wanaia.com', '+212661000001', '$2a$12$eA89/Jj5zZt8a0Nq09rOfeH2wH8.u6G9X7zUvO4.B2vS.a.B9.a..', 'Youssef', 'Bennani', 'Youssef B.', 'USER', 'ACTIVE', true, true, 'fr-MA', 'MA'),
    (2, '22222222-2222-2222-2222-222222222222', 'seller.mehdi@wanaia.com', '+212662000002', '$2a$12$eA89/Jj5zZt8a0Nq09rOfeH2wH8.u6G9X7zUvO4.B2vS.a.B9.a..', 'Mehdi', 'Alaoui', 'Mehdi A.', 'USER', 'ACTIVE', true, true, 'fr-MA', 'MA'),
    (3, '33333333-3333-3333-3333-333333333333', 'dealer.atlas@wanaia.com', '+212522000003', '$2a$12$eA89/Jj5zZt8a0Nq09rOfeH2wH8.u6G9X7zUvO4.B2vS.a.B9.a..', 'Karim', 'Tahiri', 'Atlas Motors Rep', 'DEALER', 'ACTIVE', true, true, 'fr-MA', 'MA')
ON CONFLICT (id) DO NOTHING;
SELECT setval('users_id_seq', (SELECT MAX(id) FROM users));

-- 2. Insert Demo Dealers
INSERT INTO dealers (id, name, slug, business_reg_number, tax_id, city, address, phone_public, email_public, website_url, logo_url, verification_level, is_active, rating, review_count)
VALUES
    (1, 'Atlas Mobility Motors Casablanca', 'atlas-mobility-motors-casablanca', 'RC-CASA-482910', 'IF-938201', 'Casablanca', 'Boulevard Zerktouni, Quartier Gauthier', '+212522405060', 'contact@atlasmotors.ma', 'https://atlasmotors.ma', 'https://assets.wanaia.com/dealers/atlas.png', 'CERTIFIED_PARTNER', true, 4.85, 42),
    (2, 'Rabat Premium Auto', 'rabat-premium-auto', 'RC-RABAT-129304', 'IF-748291', 'Rabat', 'Avenue Annakhil, Hay Riad', '+212537607080', 'sales@rabatauto.ma', 'https://rabatauto.ma', 'https://assets.wanaia.com/dealers/rabat_auto.png', 'BASIC_VERIFIED', true, 4.60, 18)
ON CONFLICT (id) DO NOTHING;
SELECT setval('dealers_id_seq', (SELECT MAX(id) FROM dealers));

-- 3. Insert Dealer Memberships
INSERT INTO dealer_members (id, dealer_id, user_id, role)
VALUES
    (1, 1, 3, 'DEALER_ADMIN')
ON CONFLICT (id) DO NOTHING;
SELECT setval('dealer_members_id_seq', (SELECT MAX(id) FROM dealer_members));

-- 4. Insert Demo Marketplace Listings (Cars, Motorcycles, Vans)
INSERT INTO marketplace_listings (
    id, uuid, title, slug, seller_id, seller_type, dealer_id, category_id, product_id, market_id,
    status, condition, asking_price, currency_code, mileage_km, registration_year, registration_month,
    exterior_color, interior_color, vin_masked, vin_hash, city, region, country_code, description,
    is_certified, listing_quality_score, deal_score, deal_rating, published_at, expires_at, last_verified_at
) VALUES
    -- Listing 1: Private Seller - Toyota RAV4 Hybrid (Great Deal)
    (1, '10000000-0000-0000-0000-000000000001',
     '2022 Toyota RAV4 Hybrid Dynamic+ AWD - 1ère Main Entretien Maison',
     '2022-toyota-rav4-hybrid-dynamic-awd-1-1001',
     1, 'PRIVATE_SELLER', NULL, 1, 1, 1,
     'PUBLISHED', 'USED', 330000.00, 'MAD', 45000, 2022, 6,
     'Pearl White', 'Black Leather', 'JTMBF***9821', 'd89c09a8fbc89712a8370123910283bc91823901923847291023812039120938',
     'Casablanca', 'Casablanca-Settat', 'MAR',
     'Toyota RAV4 Hybride en excellent état. Première main achetée chez Toyota Maroc. Entretien exclusif en concession avec carnet d entretien complet. Pneus récents.',
     false, 92.50, 88.00, 'GREAT_DEAL', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP + INTERVAL '27 days', CURRENT_TIMESTAMP - INTERVAL '1 day'),

    -- Listing 2: Dealer Certified - Dacia Duster 1.5 dCi
    (2, '20000000-0000-0000-0000-000000000002',
     '2023 Dacia Duster 1.5 dCi Prestige 4x2 - Certifié Atlas Motors',
     '2023-dacia-duster-15-dci-prestige-4x2-2002',
     3, 'CERTIFIED_DEALER', 1, 1, 9, 1,
     'PUBLISHED', 'CERTIFIED_PRE_OWNED', 185000.00, 'MAD', 28000, 2023, 3,
     'Iron Blue', 'Dark Fabric', 'VF1HS***1290', 'f90c12a8fbc89712a8370123910283bc91823901923847291023812039120949',
     'Casablanca', 'Casablanca-Settat', 'MAR',
     'Véhicule certifié par Atlas Motors après 110 points de contrôle. Garantie concessionnaire 12 mois pièces et main d oeuvre. Financement et reprise possibles sur place.',
     true, 96.00, 82.00, 'GOOD_DEAL', CURRENT_TIMESTAMP - INTERVAL '7 days', CURRENT_TIMESTAMP + INTERVAL '23 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),

    -- Listing 3: Private Seller - Yamaha MT-07 Motorcycle
    (3, '30000000-0000-0000-0000-000000000003',
     '2021 Yamaha MT-07 ABS Pure Black - Ligne Akrapovic Homologuée',
     '2021-yamaha-mt07-abs-pure-black-3003',
     2, 'PRIVATE_SELLER', NULL, 2, 4, 1,
     'PUBLISHED', 'USED', 75000.00, 'MAD', 16500, 2021, 9,
     'Tech Black', 'Black', 'JYARM***7812', 'e12c12a8fbc89712a8370123910283bc91823901923847291023812039120955',
     'Rabat', 'Rabat-Salé-Kénitra', 'MAR',
     'Yamaha MT07 2021 en état irréprochable. Jamais chutée, dort toujours dans un garage fermé. Équipée ligne complète Akrapovic titane, tampons de protection.',
     false, 88.00, 78.00, 'FAIR_DEAL', CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP + INTERVAL '25 days', CURRENT_TIMESTAMP - INTERVAL '1 day'),

    -- Listing 4: Dealer - Renault Master Fourgon L2H2
    (4, '40000000-0000-0000-0000-000000000004',
     '2022 Renault Master Grand Fourgon L2H2 dCi 135 - Prêt à Travailler',
     '2022-renault-master-fourgon-l2h2-dci-135-4004',
     3, 'DEALER', 1, 3, 10, 1,
     'PUBLISHED', 'USED', 245000.00, 'MAD', 62000, 2022, 11,
     'Glacier White', 'Grey Vinyl', 'VF1MA***6712', 'a44c12a8fbc89712a8370123910283bc91823901923847291023812039120977',
     'Casablanca', 'Casablanca-Settat', 'MAR',
     'Utilitaire Renault Master L2H2 parfait pour transport de marchandises ou artisan. Plancher bois et habillage latéral neufs. Révision mécanique complète effectuée.',
     false, 90.00, 84.00, 'GOOD_DEAL', CURRENT_TIMESTAMP - INTERVAL '12 days', CURRENT_TIMESTAMP + INTERVAL '18 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),

    -- Listing 5: Draft Listing for test cases
    (5, '50000000-0000-0000-0000-000000000005',
     '2024 Tesla Model Y Long Range AWD',
     '2024-tesla-model-y-long-range-5005',
     1, 'PRIVATE_SELLER', NULL, 1, 3, 1,
     'DRAFT', 'USED', 490000.00, 'MAD', 8000, 2024, 2,
     'Midnight Silver', 'White', '5YJYG***8192', 'b55c12a8fbc89712a8370123910283bc91823901923847291023812039120988',
     'Marrakech', 'Marrakech-Safi', 'MAR',
     'Tesla Model Y Dual Motor presque neuve.',
     false, 70.00, NULL, 'INSUFFICIENT_DATA', NULL, NULL, NULL)
ON CONFLICT (id) DO NOTHING;
SELECT setval('marketplace_listings_id_seq', (SELECT MAX(id) FROM marketplace_listings));

-- 5. Insert Listing Photos
INSERT INTO listing_photos (id, listing_id, photo_url, thumbnail_url, caption, display_order, is_primary, is_verified)
VALUES
    (1, 1, 'https://assets.wanaia.com/listings/rav4_front.jpg', 'https://assets.wanaia.com/listings/rav4_front_thumb.jpg', 'Vue 3/4 Avant', 1, true, true),
    (2, 1, 'https://assets.wanaia.com/listings/rav4_rear.jpg', 'https://assets.wanaia.com/listings/rav4_rear_thumb.jpg', 'Vue Arrière', 2, false, true),
    (3, 1, 'https://assets.wanaia.com/listings/rav4_interior.jpg', 'https://assets.wanaia.com/listings/rav4_interior_thumb.jpg', 'Poste de conduite', 3, false, true),
    (4, 2, 'https://assets.wanaia.com/listings/duster_front.jpg', 'https://assets.wanaia.com/listings/duster_front_thumb.jpg', 'Face Avant Prestige', 1, true, true),
    (5, 2, 'https://assets.wanaia.com/listings/duster_side.jpg', 'https://assets.wanaia.com/listings/duster_side_thumb.jpg', 'Profil Duster', 2, false, true),
    (6, 3, 'https://assets.wanaia.com/listings/mt07_main.jpg', 'https://assets.wanaia.com/listings/mt07_main_thumb.jpg', 'Yamaha MT-07 Studio', 1, true, false),
    (7, 4, 'https://assets.wanaia.com/listings/master_van.jpg', 'https://assets.wanaia.com/listings/master_van_thumb.jpg', 'Master Fourgon Blanc', 1, true, true)
ON CONFLICT (id) DO NOTHING;
SELECT setval('listing_photos_id_seq', (SELECT MAX(id) FROM listing_photos));

-- 6. Insert Listing Price History
INSERT INTO listing_price_history (id, listing_id, price, currency_code, change_reason, recorded_by_user_id, recorded_at)
VALUES
    (1, 1, 350000.00, 'MAD', 'INITIAL_LISTING', 1, CURRENT_TIMESTAMP - INTERVAL '10 days'),
    (2, 1, 330000.00, 'MAD', 'PRICE_REDUCTION', 1, CURRENT_TIMESTAMP - INTERVAL '3 days'),
    (3, 2, 185000.00, 'MAD', 'INITIAL_LISTING', 3, CURRENT_TIMESTAMP - INTERVAL '7 days'),
    (4, 3, 79000.00, 'MAD', 'INITIAL_LISTING', 2, CURRENT_TIMESTAMP - INTERVAL '15 days'),
    (5, 3, 75000.00, 'MAD', 'PRICE_REDUCTION', 2, CURRENT_TIMESTAMP - INTERVAL '5 days'),
    (6, 4, 245000.00, 'MAD', 'INITIAL_LISTING', 3, CURRENT_TIMESTAMP - INTERVAL '12 days'),
    (7, 5, 490000.00, 'MAD', 'INITIAL_LISTING', 1, CURRENT_TIMESTAMP - INTERVAL '1 day')
ON CONFLICT (id) DO NOTHING;
SELECT setval('listing_price_history_id_seq', (SELECT MAX(id) FROM listing_price_history));

-- 7. Insert Listing Provenance Records
INSERT INTO listing_provenance_records (id, listing_id, field_name, provenance_source, verification_status, confidence_score, evidence_notes, recorded_at)
VALUES
    (1, 1, 'MILEAGE', 'SELLER_DECLARED', 'VERIFIED', 0.95, 'Carnet d entretien officiel Toyota Maroc inspecté', CURRENT_TIMESTAMP - INTERVAL '3 days'),
    (2, 1, 'ASKING_PRICE', 'SELLER_DECLARED', 'VERIFIED', 1.00, 'Prix saisi directement par le propriétaire', CURRENT_TIMESTAMP - INTERVAL '3 days'),
    (3, 2, 'MILEAGE', 'DEALER_VERIFIED', 'VERIFIED', 0.99, 'Contrôle technique Atlas Motors 110 points', CURRENT_TIMESTAMP - INTERVAL '7 days'),
    (4, 2, 'CONDITION', 'INSPECTION_VERIFIED', 'VERIFIED', 0.98, 'Rapport de certification disponible en concession', CURRENT_TIMESTAMP - INTERVAL '7 days'),
    (5, 3, 'MILEAGE', 'SELLER_DECLARED', 'UNVERIFIED', 0.85, 'Déclaration vendeur particulier', CURRENT_TIMESTAMP - INTERVAL '5 days'),
    (6, 4, 'SPECIFICATIONS', 'CATALOG_GROUNDED', 'VERIFIED', 1.00, 'Aligné sur le catalogue constructeur Renault Master', CURRENT_TIMESTAMP - INTERVAL '12 days')
ON CONFLICT (id) DO NOTHING;
SELECT setval('listing_provenance_records_id_seq', (SELECT MAX(id) FROM listing_provenance_records));
