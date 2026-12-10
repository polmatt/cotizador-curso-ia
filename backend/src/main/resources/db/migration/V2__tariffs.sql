-- Tarifas (05-datos-iniciales §2, §5, §6 y §7).

-- §2 Zonas
INSERT INTO zones (code, name, factor) VALUES
    ('ZONA_1', 'CABA', 1.2000),
    ('ZONA_2', 'Gran Buenos Aires', 1.1500),
    ('ZONA_3', 'La Plata', 1.1000),
    ('ZONA_4', 'Córdoba Capital', 1.0500),
    ('ZONA_5', 'Rosario', 1.1000),
    ('ZONA_6', 'Interior de Buenos Aires', 1.0000),
    ('ZONA_7', 'Interior del país', 0.9500);

-- §5 Planes
INSERT INTO plans (code, name, description, monthly_rate, display_order) VALUES
    ('RC', 'RC — Responsabilidad civil', 'Daños a terceros', 0.0010, 1),
    ('THIRD_PARTY_FULL', 'Terceros completo', 'RC + robo e incendio totales y parciales + destrucción total + granizo + cristales', 0.0025, 2),
    ('ALL_RISK', 'Todo riesgo', 'Terceros completo + daños parciales al propio vehículo', 0.0045, 3);

-- §6 Tipos de uso
INSERT INTO usage_types (code, name, factor, display_order) VALUES
    ('PRIVATE', 'Particular', 1.0000, 1),
    ('COMMERCIAL', 'Comercial', 1.1000, 2),
    ('TAXI', 'Taxi / remís', 1.4000, 3),
    ('CARGO', 'Transporte de carga', 1.2500, 4),
    ('PASSENGER', 'Transporte de pasajeros', 1.3500, 5),
    ('AGRICULTURAL', 'Agrícola', 1.0500, 6),
    ('DELIVERY', 'Delivery', 1.3000, 7);

-- §6 Usos permitidos por tipo de vehículo (17 filas)
INSERT INTO usage_type_vehicle_types (usage_type_code, vehicle_type) VALUES
    ('PRIVATE', 'AUTO'),
    ('PRIVATE', 'MOTO'),
    ('PRIVATE', 'CAMIONETA'),
    ('PRIVATE', 'CAMION'),
    ('COMMERCIAL', 'AUTO'),
    ('COMMERCIAL', 'MOTO'),
    ('COMMERCIAL', 'CAMIONETA'),
    ('COMMERCIAL', 'CAMION'),
    ('TAXI', 'AUTO'),
    ('CARGO', 'CAMIONETA'),
    ('CARGO', 'CAMION'),
    ('PASSENGER', 'CAMION'),
    ('AGRICULTURAL', 'CAMIONETA'),
    ('AGRICULTURAL', 'CAMION'),
    ('DELIVERY', 'AUTO'),
    ('DELIVERY', 'MOTO'),
    ('DELIVERY', 'CAMIONETA');

-- §7 Factores por antigüedad del vehículo
INSERT INTO vehicle_age_factors (id, min_age, max_age, factor) OVERRIDING SYSTEM VALUE VALUES
    (1, 0, 2, 1.0000),
    (2, 3, 5, 1.0500),
    (3, 6, 10, 1.1000),
    (4, 11, NULL, 1.2000);

-- §7 Factores por edad del conductor (solo personas físicas)
INSERT INTO driver_age_factors (id, min_age, max_age, factor) OVERRIDING SYSTEM VALUE VALUES
    (1, 18, 24, 1.3000),
    (2, 25, 29, 1.1500),
    (3, 30, 59, 1.0000),
    (4, 60, 69, 1.0500),
    (5, 70, NULL, 1.1500);

-- §7 Parámetros
INSERT INTO tariff_parameters (key, value) VALUES
    ('TAX_RATE', 0.2100),
    ('COMPANY_DRIVER_FACTOR', 1.0000);

ALTER TABLE vehicle_age_factors ALTER COLUMN id RESTART WITH 5;
ALTER TABLE driver_age_factors ALTER COLUMN id RESTART WITH 6;
