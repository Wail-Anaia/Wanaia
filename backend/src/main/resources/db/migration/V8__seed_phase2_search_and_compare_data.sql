-- ============================================================================
-- WANAIA — Flyway Migration V8: Phase 2 Search & Comparison Mobility Dataset
-- ============================================================================

-- 1. Insert Additional Brands (Motorcycles & Global Auto)
INSERT INTO brands (id, category_id, name, slug, logo_url, country_of_origin, founded_year, is_active, display_order)
VALUES 
    (5, 2, 'BMW Motorrad', 'bmw-motorrad', 'https://assets.wanaia.com/brands/bmw.png', 'DEU', 1916, true, 5),
    (6, 1, 'Peugeot', 'peugeot', 'https://assets.wanaia.com/brands/peugeot.png', 'FRA', 1810, true, 6),
    (7, 1, 'Mercedes-Benz', 'mercedes-benz', 'https://assets.wanaia.com/brands/mercedes.png', 'DEU', 1926, true, 7),
    (8, 1, 'Dacia', 'dacia', 'https://assets.wanaia.com/brands/dacia.png', 'ROU', 1966, true, 8),
    (9, 3, 'Ford Commercial', 'ford-commercial', 'https://assets.wanaia.com/brands/ford.png', 'USA', 1903, true, 9),
    (10, 2, 'Honda Moto', 'honda-moto', 'https://assets.wanaia.com/brands/honda.png', 'JPN', 1948, true, 10)
ON CONFLICT (id) DO NOTHING;
SELECT setval('brands_id_seq', (SELECT MAX(id) FROM brands));

-- 2. Insert Models
INSERT INTO models (id, brand_id, name, slug, segment_code, is_active)
VALUES
    -- Motorcycles
    (5, 10, 'CB500X', 'cb500x', 'ADVENTURE_A2', true),
    (6, 5, 'R 1250 GS', 'r-1250-gs', 'ADVENTURE_MAXI', true),
    -- Cars
    (7, 6, '3008', '3008', 'C_SUV', true),
    (8, 7, 'C-Class', 'c-class', 'D_PREMIUM_SEDAN', true),
    (9, 8, 'Sandero', 'sandero', 'B_HATCHBACK', true),
    -- Commercial Vans (Renault brand id=2, Ford brand id=9)
    (10, 2, 'Master', 'master', 'LARGE_VAN', true),
    (11, 9, 'Transit Custom', 'transit-custom', 'MEDIUM_VAN', true)
ON CONFLICT (id) DO NOTHING;
SELECT setval('models_id_seq', (SELECT MAX(id) FROM models));

-- 3. Insert Generations
INSERT INTO generations (id, model_id, name, slug, internal_platform_code, start_year, end_year, is_current)
VALUES
    (5, 5, '2nd Gen (CB500X)', '2019-cb500x', 'PC64', 2019, 2025, true),
    (6, 6, '1st Gen (R1250GS)', '2018-r1250gs', 'K50', 2018, 2024, true),
    (7, 7, '3rd Gen (3008 III)', '2024-3008-3', 'STLA-M', 2024, 2030, true),
    (8, 8, '5th Gen (W206)', '2021-w206', 'MRA2', 2021, 2027, true),
    (9, 9, '3rd Gen (Sandero III)', '2020-sandero-3', 'CMF-B', 2020, 2026, true),
    (10, 10, '4th Gen (Master IV)', '2020-master-4', 'X62', 2020, 2026, true),
    (11, 11, '2nd Gen (Transit Custom)', '2023-transit-custom', 'V710', 2023, 2029, true)
ON CONFLICT (id) DO NOTHING;
SELECT setval('generations_id_seq', (SELECT MAX(id) FROM generations));

-- 4. Insert Powertrain Configurations
INSERT INTO powertrain_configurations (
    id, code, propulsion_type, primary_fuel, drive_layout, combined_power_hp, combined_power_kw, combined_torque_nm,
    acceleration_0_100_s, top_speed_kmh, wltp_consumption_metric, wltp_co2_gkm, ev_range_wltp_km
) VALUES
    -- Honda CB500X (ICE 471cc)
    (5, 'HONDA_CB500X_ICE', 'ICE', 'PETROL', 'CHAIN_DRIVE', 47, 35, 43, 5.60, 175, 3.6, 80, NULL),
    -- BMW R 1250 GS (ICE 1254cc Boxer)
    (6, 'BMW_R1250GS_BOXER', 'ICE', 'PETROL', 'SHAFT_DRIVE', 136, 100, 143, 3.60, 219, 4.75, 110, NULL),
    -- Peugeot 3008 Hybrid 136 e-DCS6
    (7, 'PSA_HYBRID_136_EB2', 'MHEV', 'PETROL', 'FWD', 136, 100, 230, 10.20, 201, 5.5, 124, 0),
    -- Mercedes C 220 d (Diesel Mild Hybrid)
    (8, 'MB_OM654_220D_MHEV', 'MHEV', 'DIESEL', 'RWD', 200, 147, 440, 7.30, 245, 4.8, 126, 0),
    -- Dacia Sandero Stepway TCe 90
    (9, 'DACIA_TCE_90_BVM6', 'ICE', 'PETROL', 'FWD', 90, 66, 160, 12.00, 178, 5.3, 119, NULL),
    -- Renault Master dCi 135 L2H2
    (10, 'RENAULT_M9T_DCI_135', 'ICE', 'DIESEL', 'FWD', 135, 99, 360, 14.50, 155, 8.2, 215, NULL),
    -- Ford Transit Custom 2.0 EcoBlue 136
    (11, 'FORD_ECOBLUE_20_136', 'ICE', 'DIESEL', 'FWD', 136, 100, 360, 13.20, 160, 7.1, 186, NULL)
ON CONFLICT (id) DO NOTHING;
SELECT setval('powertrain_configurations_id_seq', (SELECT MAX(id) FROM powertrain_configurations));

-- 5. Insert Mobility Products
INSERT INTO mobility_products (
    id, uuid, generation_id, variant_name, slug, body_style, powertrain_config_id,
    curb_weight_kg, length_mm, width_mm, height_mm, wheelbase_mm, boot_capacity_liters, seat_count, safety_rating_ncap, is_active
) VALUES
    -- ID 5: Honda CB500X
    (5, '55555555-5555-5555-5555-555555555555', 5, 'CB500X ABS', 'honda-cb500x-abs',
     'ADVENTURE', 5, 199, 2155, 830, 1410, 1445, NULL, 2, NULL, TRUE),
    -- ID 6: BMW R 1250 GS
    (6, '66666666-6666-6666-6666-666666666666', 6, 'R 1250 GS Triple Black', 'bmw-r-1250-gs-triple-black',
     'ADVENTURE', 6, 249, 2207, 952, 1430, 1514, NULL, 2, NULL, TRUE),
    -- ID 7: Peugeot 3008 Hybrid 136
    (7, '77777777-7777-7777-7777-777777777777', 7, 'Allure Hybrid 136 e-DCS6', 'allure-hybrid-136-e-dcs6',
     'SUV', 7, 1573, 4542, 1895, 1641, 2739, 520, 5, 5.0, TRUE),
    -- ID 8: Mercedes-Benz C-Class C220d
    (8, '88888888-8888-8888-8888-888888888888', 8, 'C 220 d AMG Line', 'c-220-d-amg-line',
     'SEDAN', 8, 1755, 4751, 1820, 1438, 2865, 455, 5, 5.0, TRUE),
    -- ID 9: Dacia Sandero Stepway
    (9, '99999999-9999-9999-9999-999999999999', 9, 'Stepway Expression TCe 90', 'stepway-expression-tce-90',
     'CROSSOVER', 9, 1106, 4099, 1848, 1535, 2604, 328, 5, 2.0, TRUE),
    -- ID 10: Renault Master Van
    (10, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 10, 'Fourgon L2H2 dCi 135', 'fourgon-l2h2-dci-135',
     'VAN', 10, 2048, 5575, 2070, 2499, 3682, 10800, 3, NULL, TRUE),
    -- ID 11: Ford Transit Custom
    (11, 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 11, 'Trend 2.0 EcoBlue 136', 'trend-2-0-ecoblue-136',
     'VAN', 11, 1910, 5050, 2032, 1961, 3100, 6800, 3, NULL, TRUE)
ON CONFLICT (id) DO NOTHING;
SELECT setval('mobility_products_id_seq', (SELECT MAX(id) FROM mobility_products));

-- 6. Insert Market Availability & Sovereign Pricing (Morocco MAD & France EUR)
INSERT INTO market_availabilities (
    id, product_id, market_id, model_year_id, local_trim_name, msrp_base_price, currency_code,
    fiscal_horsepower_cv, annual_vignette_tax, warranty_years, warranty_km, is_orderable, effective_date
) VALUES
    -- Honda CB500X
    (5, 5, 1, 2, 'Honda CB500X (Maroc)', 79000.00, 'MAD', 5, 800.00, 2, 20000, true, '2025-01-01'),
    (6, 5, 2, 2, 'Honda CB500X (France)', 7299.00, 'EUR', 5, 0.00, 5, NULL, true, '2025-01-01'),
    -- BMW R 1250 GS
    (7, 6, 1, 2, 'BMW R 1250 GS (Maroc)', 235000.00, 'MAD', 11, 2500.00, 3, 50000, true, '2025-01-01'),
    (8, 6, 2, 2, 'BMW R 1250 GS (France)', 20900.00, 'EUR', 11, 0.00, 3, NULL, true, '2025-01-01'),
    -- Peugeot 3008 Hybrid 136
    (9, 7, 1, 2, 'Peugeot 3008 Allure Hybride 136 (Maroc)', 340000.00, 'MAD', 8, 1500.00, 3, 100000, true, '2025-01-01'),
    (10, 7, 2, 2, 'Peugeot 3008 Allure Hybride 136 (France)', 38490.00, 'EUR', 8, 0.00, 2, NULL, true, '2025-01-01'),
    -- Mercedes C 220 d AMG Line
    (11, 8, 1, 2, 'Mercedes-Benz Classe C 220 d AMG (Maroc)', 620000.00, 'MAD', 9, 3000.00, 2, 60000, true, '2025-01-01'),
    (12, 8, 2, 2, 'Mercedes-Benz Classe C 220 d AMG (France)', 58200.00, 'EUR', 9, 0.00, 2, NULL, true, '2025-01-01'),
    -- Dacia Sandero Stepway
    (13, 9, 1, 2, 'Dacia Sandero Stepway Expression (Maroc)', 155000.00, 'MAD', 6, 650.00, 3, 100000, true, '2025-01-01'),
    (14, 9, 2, 2, 'Dacia Sandero Stepway Expression (France)', 15200.00, 'EUR', 6, 0.00, 3, 100000, true, '2025-01-01'),
    -- Renault Master
    (15, 10, 1, 2, 'Renault Master Fourgon L2H2 (Maroc)', 320000.00, 'MAD', 8, 1500.00, 2, 100000, true, '2025-01-01'),
    (16, 10, 2, 2, 'Renault Master Fourgon L2H2 (France)', 36500.00, 'EUR', 8, 0.00, 2, NULL, true, '2025-01-01'),
    -- Ford Transit Custom
    (17, 11, 1, 2, 'Ford Transit Custom Trend (Maroc)', 345000.00, 'MAD', 8, 1500.00, 3, 100000, true, '2025-01-01'),
    (18, 11, 2, 2, 'Ford Transit Custom Trend (France)', 35900.00, 'EUR', 8, 0.00, 2, NULL, true, '2025-01-01')
ON CONFLICT (id) DO NOTHING;
SELECT setval('market_availabilities_id_seq', (SELECT MAX(id) FROM market_availabilities));
