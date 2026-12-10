-- Ubicaciones y catálogo de vehículos (05-datos-iniciales §3 y §8).

-- §3 Ubicaciones
INSERT INTO locations (id, province, name, zone_code) OVERRIDING SYSTEM VALUE VALUES
    (1, 'CABA', 'CABA', 'ZONA_1'),
    (2, 'Buenos Aires', 'Quilmes', 'ZONA_2'),
    (3, 'Buenos Aires', 'La Matanza', 'ZONA_2'),
    (4, 'Buenos Aires', 'San Isidro', 'ZONA_2'),
    (5, 'Buenos Aires', 'La Plata', 'ZONA_3'),
    (6, 'Buenos Aires', 'Mar del Plata', 'ZONA_6'),
    (7, 'Córdoba', 'Córdoba', 'ZONA_4'),
    (8, 'Córdoba', 'Villa María', 'ZONA_7'),
    (9, 'Santa Fe', 'Rosario', 'ZONA_5'),
    (10, 'Mendoza', 'Mendoza', 'ZONA_7');

-- §8.1 Marcas
INSERT INTO brands (id, name) OVERRIDING SYSTEM VALUE VALUES
    (1, 'Toyota'),
    (2, 'Volkswagen'),
    (3, 'Fiat'),
    (4, 'Honda'),
    (5, 'Yamaha'),
    (6, 'Motomel'),
    (7, 'Ford'),
    (8, 'Mercedes-Benz'),
    (9, 'Iveco'),
    (10, 'Scania');

-- §8.2 Modelos
INSERT INTO vehicle_models (id, brand_id, vehicle_type, name, available_from_year) OVERRIDING SYSTEM VALUE VALUES
    (1, 1, 'AUTO', 'Etios', 2010),
    (2, 1, 'AUTO', 'Corolla', 2010),
    (3, 2, 'AUTO', 'Gol', 2010),
    (4, 2, 'AUTO', 'Polo', 2018),
    (5, 3, 'AUTO', 'Cronos', 2018),
    (6, 3, 'AUTO', 'Argo', 2010),
    (7, 4, 'MOTO', 'Wave 110', 2010),
    (8, 4, 'MOTO', 'CB 250 Twister', 2010),
    (9, 5, 'MOTO', 'YBR 125', 2010),
    (10, 5, 'MOTO', 'FZ 25', 2010),
    (11, 6, 'MOTO', 'Blitz 110', 2010),
    (12, 6, 'MOTO', 'Skua 250', 2010),
    (13, 1, 'CAMIONETA', 'Hilux', 2010),
    (14, 1, 'CAMIONETA', 'SW4', 2010),
    (15, 7, 'CAMIONETA', 'Ranger', 2010),
    (16, 7, 'CAMIONETA', 'Maverick', 2022),
    (17, 2, 'CAMIONETA', 'Amarok', 2010),
    (18, 2, 'CAMIONETA', 'Saveiro', 2010),
    (19, 8, 'CAMION', 'Accelo', 2010),
    (20, 8, 'CAMION', 'Atego', 2010),
    (21, 9, 'CAMION', 'Tector', 2010),
    (22, 9, 'CAMION', 'Daily', 2010),
    (23, 10, 'CAMION', 'Serie P', 2010),
    (24, 10, 'CAMION', 'Serie R', 2010);

-- §8.2 Versiones: Base (id = 2 × model_id − 1, orden 1) y Full (id = 2 × model_id, orden 2)
INSERT INTO vehicle_versions (id, model_id, name, display_order) OVERRIDING SYSTEM VALUE VALUES
    (1, 1, 'Base', 1),   (2, 1, 'Full', 2),
    (3, 2, 'Base', 1),   (4, 2, 'Full', 2),
    (5, 3, 'Base', 1),   (6, 3, 'Full', 2),
    (7, 4, 'Base', 1),   (8, 4, 'Full', 2),
    (9, 5, 'Base', 1),   (10, 5, 'Full', 2),
    (11, 6, 'Base', 1),  (12, 6, 'Full', 2),
    (13, 7, 'Base', 1),  (14, 7, 'Full', 2),
    (15, 8, 'Base', 1),  (16, 8, 'Full', 2),
    (17, 9, 'Base', 1),  (18, 9, 'Full', 2),
    (19, 10, 'Base', 1), (20, 10, 'Full', 2),
    (21, 11, 'Base', 1), (22, 11, 'Full', 2),
    (23, 12, 'Base', 1), (24, 12, 'Full', 2),
    (25, 13, 'Base', 1), (26, 13, 'Full', 2),
    (27, 14, 'Base', 1), (28, 14, 'Full', 2),
    (29, 15, 'Base', 1), (30, 15, 'Full', 2),
    (31, 16, 'Base', 1), (32, 16, 'Full', 2),
    (33, 17, 'Base', 1), (34, 17, 'Full', 2),
    (35, 18, 'Base', 1), (36, 18, 'Full', 2),
    (37, 19, 'Base', 1), (38, 19, 'Full', 2),
    (39, 20, 'Base', 1), (40, 20, 'Full', 2),
    (41, 21, 'Base', 1), (42, 21, 'Full', 2),
    (43, 22, 'Base', 1), (44, 22, 'Full', 2),
    (45, 23, 'Base', 1), (46, 23, 'Full', 2),
    (47, 24, 'Base', 1), (48, 24, 'Full', 2);

-- §8.2 Valuaciones 0 km (Full = Base × 1,15)
INSERT INTO vehicle_valuations (version_id, value_0km) VALUES
    (1, 22000000.00),  (2, 25300000.00),
    (3, 38000000.00),  (4, 43700000.00),
    (5, 18000000.00),  (6, 20700000.00),
    (7, 28000000.00),  (8, 32200000.00),
    (9, 25000000.00),  (10, 28750000.00),
    (11, 23000000.00), (12, 26450000.00),
    (13, 2500000.00),  (14, 2875000.00),
    (15, 7000000.00),  (16, 8050000.00),
    (17, 4000000.00),  (18, 4600000.00),
    (19, 7500000.00),  (20, 8625000.00),
    (21, 1800000.00),  (22, 2070000.00),
    (23, 4500000.00),  (24, 5175000.00),
    (25, 55000000.00), (26, 63250000.00),
    (27, 70000000.00), (28, 80500000.00),
    (29, 52000000.00), (30, 59800000.00),
    (31, 45000000.00), (32, 51750000.00),
    (33, 60000000.00), (34, 69000000.00),
    (35, 26000000.00), (36, 29900000.00),
    (37, 85000000.00), (38, 97750000.00),
    (39, 120000000.00), (40, 138000000.00),
    (41, 110000000.00), (42, 126500000.00),
    (43, 70000000.00), (44, 80500000.00),
    (45, 150000000.00), (46, 172500000.00),
    (47, 210000000.00), (48, 241500000.00);

ALTER TABLE locations ALTER COLUMN id RESTART WITH 11;
ALTER TABLE brands ALTER COLUMN id RESTART WITH 11;
ALTER TABLE vehicle_models ALTER COLUMN id RESTART WITH 25;
ALTER TABLE vehicle_versions ALTER COLUMN id RESTART WITH 49;
