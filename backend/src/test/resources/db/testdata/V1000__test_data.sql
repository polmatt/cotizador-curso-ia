-- Datos solo para tests (05-datos-iniciales §9, decisión D15). Ids desde 901.

-- §9.1 Clientes
INSERT INTO customers (id, document_type, document_number, customer_type, first_name, last_name, birth_date,
                       business_name, email, phone, address, postal_code, location_id) OVERRIDING SYSTEM VALUE VALUES
    (901, 'DNI', '44987654', 'PERSON', 'Sofía', 'Acosta', DATE '2008-11-20',
        NULL, 'sofia.acosta@correo.test', '11 4555-0901', 'Calle Falsa 101', 'C1043', 1),
    (902, 'DNI', '45123456', 'PERSON', 'Tomás', 'Medina', DATE '2008-11-21',
        NULL, 'tomas.medina@correo.test', '11 4555-0902', 'Calle Falsa 102', 'B1754', 3),
    (903, 'DNI', '20111222', 'PERSON', 'Raúl', 'Benítez', DATE '1960-01-10',
        NULL, 'raul.benitez@correo.test', '11 4555-0903', 'Calle Falsa 103', 'B7600', 6);

-- §9.2 Versión sin valuación (no tiene fila en vehicle_valuations)
INSERT INTO vehicle_versions (id, model_id, name, display_order) OVERRIDING SYSTEM VALUE VALUES
    (901, 1, 'XLS (sin valuación)', 3);

ALTER TABLE customers ALTER COLUMN id RESTART WITH 904;
ALTER TABLE vehicle_versions ALTER COLUMN id RESTART WITH 902;
