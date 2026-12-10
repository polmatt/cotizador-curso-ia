-- Productores y clientes de demo (05-datos-iniciales §1 y §4).

-- §1 Productores. password_hash: BCrypt (costo 10) de la contraseña de demo de 05 §1.
INSERT INTO producers (id, full_name, email, password_hash, license_number) OVERRIDING SYSTEM VALUE VALUES
    (1, 'Ana Torres', 'ana.torres@aseguradora.test', '$2a$10$xVxAg38L/DYBoFwN83ksseBeIfZKb7Kfz8yShR/lgw.mBUyr2QC2q', '12345'),
    (2, 'Diego Sosa', 'diego.sosa@aseguradora.test', '$2a$10$jsffRJcOb3lVYaxloaZWmeialM2BGb7u7A5po3hfvtcZAlzsXFGZK', '67890');

-- §4 Clientes. Los CUIT se guardan sin guiones.
INSERT INTO customers (id, document_type, document_number, customer_type, first_name, last_name, birth_date,
                       business_name, email, phone, address, postal_code, location_id) OVERRIDING SYSTEM VALUE VALUES
    (1, 'DNI', '30123456', 'PERSON', 'Lucía', 'Fernández', DATE '2004-03-15',
        NULL, 'lucia.fernandez@correo.test', '11 4555-0101', 'Av. Corrientes 1234, piso 3 A', 'C1043', 1),
    (2, 'DNI', '35987654', 'PERSON', 'Martín', 'Gómez', DATE '1999-07-02',
        NULL, 'martin.gomez@correo.test', '11 4555-0102', 'Mitre 567', 'B1878', 2),
    (3, 'DNI', '25456789', 'PERSON', 'Carolina', 'Ruiz', DATE '1981-05-10',
        NULL, 'carolina.ruiz@correo.test', '351 455-0103', 'Bv. San Juan 890', 'X5000', 7),
    (4, 'DNI', '8765432', 'PERSON', 'Jorge', 'Pereyra', DATE '1954-02-08',
        NULL, 'jorge.pereyra@correo.test', '261 455-0104', 'San Martín 1500', 'M5500', 10),
    (5, 'CUIT', '30712345671', 'COMPANY', NULL, NULL, NULL,
        'Transportes del Litoral S.A.', 'contacto@transporteslitoral.test', '341 455-0105', 'Av. Pellegrini 2500', 'S2000', 9),
    (6, 'CUIT', '30709876542', 'COMPANY', NULL, NULL, NULL,
        'Agro Pampa S.R.L.', 'administracion@agropampa.test', '221 455-0106', 'Calle 7 n.º 1020', 'B1900', 5);

ALTER TABLE producers ALTER COLUMN id RESTART WITH 3;
ALTER TABLE customers ALTER COLUMN id RESTART WITH 7;
