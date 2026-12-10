-- Esquema completo (01-modelo-de-datos §3).

-- 3.1 producers
CREATE TABLE producers (
    id             BIGINT GENERATED ALWAYS AS IDENTITY,
    full_name      VARCHAR(100) NOT NULL,
    email          VARCHAR(150) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    license_number VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_producers PRIMARY KEY (id),
    CONSTRAINT uq_producers_email UNIQUE (email)
);

-- 3.2 zones
CREATE TABLE zones (
    code   VARCHAR(10)  NOT NULL,
    name   VARCHAR(50)  NOT NULL,
    factor NUMERIC(7,4) NOT NULL,
    CONSTRAINT pk_zones PRIMARY KEY (code),
    CONSTRAINT ck_zones_factor CHECK (factor > 0)
);

-- 3.3 locations
CREATE TABLE locations (
    id        BIGINT GENERATED ALWAYS AS IDENTITY,
    province  VARCHAR(50) NOT NULL,
    name      VARCHAR(80) NOT NULL,
    zone_code VARCHAR(10) NOT NULL,
    CONSTRAINT pk_locations PRIMARY KEY (id),
    CONSTRAINT uq_locations_province_name UNIQUE (province, name),
    CONSTRAINT fk_locations_zone FOREIGN KEY (zone_code) REFERENCES zones (code) ON DELETE RESTRICT
);

-- 3.4 customers
CREATE TABLE customers (
    id              BIGINT GENERATED ALWAYS AS IDENTITY,
    document_type   VARCHAR(4)   NOT NULL,
    document_number VARCHAR(11)  NOT NULL,
    customer_type   VARCHAR(10)  NOT NULL,
    first_name      VARCHAR(60),
    last_name       VARCHAR(60),
    birth_date      DATE,
    business_name   VARCHAR(120),
    email           VARCHAR(150) NOT NULL,
    phone           VARCHAR(30)  NOT NULL,
    address         VARCHAR(150) NOT NULL,
    postal_code     VARCHAR(10)  NOT NULL,
    location_id     BIGINT       NOT NULL,
    CONSTRAINT pk_customers PRIMARY KEY (id),
    CONSTRAINT uq_customers_document UNIQUE (document_type, document_number),
    CONSTRAINT ck_customers_document_type CHECK (document_type IN ('DNI', 'CUIT')),
    CONSTRAINT ck_customers_customer_type CHECK (customer_type IN ('PERSON', 'COMPANY')),
    CONSTRAINT ck_customers_type_fields CHECK (
        (document_type = 'DNI' AND customer_type = 'PERSON'
            AND first_name IS NOT NULL AND last_name IS NOT NULL AND birth_date IS NOT NULL
            AND business_name IS NULL)
        OR
        (document_type = 'CUIT' AND customer_type = 'COMPANY'
            AND business_name IS NOT NULL
            AND first_name IS NULL AND last_name IS NULL AND birth_date IS NULL)
    ),
    CONSTRAINT ck_customers_document_format CHECK (
        (document_type = 'DNI' AND document_number ~ '^[0-9]{7,8}$')
        OR
        (document_type = 'CUIT' AND document_number ~ '^[0-9]{11}$')
    ),
    CONSTRAINT fk_customers_location FOREIGN KEY (location_id) REFERENCES locations (id) ON DELETE RESTRICT
);

-- 3.5 usage_types
CREATE TABLE usage_types (
    code          VARCHAR(20)  NOT NULL,
    name          VARCHAR(50)  NOT NULL,
    factor        NUMERIC(7,4) NOT NULL,
    display_order SMALLINT     NOT NULL,
    CONSTRAINT pk_usage_types PRIMARY KEY (code),
    CONSTRAINT ck_usage_types_factor CHECK (factor > 0)
);

-- 3.6 usage_type_vehicle_types
CREATE TABLE usage_type_vehicle_types (
    usage_type_code VARCHAR(20) NOT NULL,
    vehicle_type    VARCHAR(10) NOT NULL,
    CONSTRAINT pk_usage_type_vehicle_types PRIMARY KEY (usage_type_code, vehicle_type),
    CONSTRAINT ck_usage_type_vehicle_types_vehicle_type CHECK (vehicle_type IN ('AUTO', 'MOTO', 'CAMIONETA', 'CAMION')),
    CONSTRAINT fk_usage_type_vehicle_types_usage FOREIGN KEY (usage_type_code) REFERENCES usage_types (code) ON DELETE RESTRICT
);

-- 3.7 plans
CREATE TABLE plans (
    code          VARCHAR(20)  NOT NULL,
    name          VARCHAR(50)  NOT NULL,
    description   VARCHAR(200) NOT NULL,
    monthly_rate  NUMERIC(7,4) NOT NULL,
    display_order SMALLINT     NOT NULL,
    CONSTRAINT pk_plans PRIMARY KEY (code),
    CONSTRAINT ck_plans_monthly_rate CHECK (monthly_rate > 0)
);

-- 3.8 Tarifas
CREATE TABLE vehicle_age_factors (
    id      BIGINT GENERATED ALWAYS AS IDENTITY,
    min_age SMALLINT     NOT NULL,
    max_age SMALLINT,
    factor  NUMERIC(7,4) NOT NULL,
    CONSTRAINT pk_vehicle_age_factors PRIMARY KEY (id),
    CONSTRAINT ck_vehicle_age_factors_min_age CHECK (min_age >= 0)
);

CREATE TABLE driver_age_factors (
    id      BIGINT GENERATED ALWAYS AS IDENTITY,
    min_age SMALLINT     NOT NULL,
    max_age SMALLINT,
    factor  NUMERIC(7,4) NOT NULL,
    CONSTRAINT pk_driver_age_factors PRIMARY KEY (id),
    CONSTRAINT ck_driver_age_factors_min_age CHECK (min_age >= 0)
);

CREATE TABLE tariff_parameters (
    key   VARCHAR(40)  NOT NULL,
    value NUMERIC(7,4) NOT NULL,
    CONSTRAINT pk_tariff_parameters PRIMARY KEY (key)
);

-- 3.9 Catálogo de vehículos
CREATE TABLE brands (
    id   BIGINT GENERATED ALWAYS AS IDENTITY,
    name VARCHAR(50) NOT NULL,
    CONSTRAINT pk_brands PRIMARY KEY (id),
    CONSTRAINT uq_brands_name UNIQUE (name)
);

CREATE TABLE vehicle_models (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY,
    brand_id            BIGINT      NOT NULL,
    vehicle_type        VARCHAR(10) NOT NULL,
    name                VARCHAR(50) NOT NULL,
    available_from_year SMALLINT    NOT NULL,
    CONSTRAINT pk_vehicle_models PRIMARY KEY (id),
    CONSTRAINT uq_vehicle_models_brand_type_name UNIQUE (brand_id, vehicle_type, name),
    CONSTRAINT ck_vehicle_models_vehicle_type CHECK (vehicle_type IN ('AUTO', 'MOTO', 'CAMIONETA', 'CAMION')),
    CONSTRAINT ck_vehicle_models_available_from_year CHECK (available_from_year >= 2010),
    CONSTRAINT fk_vehicle_models_brand FOREIGN KEY (brand_id) REFERENCES brands (id) ON DELETE RESTRICT
);

CREATE TABLE vehicle_versions (
    id            BIGINT GENERATED ALWAYS AS IDENTITY,
    model_id      BIGINT      NOT NULL,
    name          VARCHAR(50) NOT NULL,
    display_order SMALLINT    NOT NULL,
    CONSTRAINT pk_vehicle_versions PRIMARY KEY (id),
    CONSTRAINT fk_vehicle_versions_model FOREIGN KEY (model_id) REFERENCES vehicle_models (id) ON DELETE RESTRICT
);

CREATE TABLE vehicle_valuations (
    version_id BIGINT        NOT NULL,
    value_0km  NUMERIC(15,2) NOT NULL,
    CONSTRAINT pk_vehicle_valuations PRIMARY KEY (version_id),
    CONSTRAINT ck_vehicle_valuations_value_0km CHECK (value_0km > 0),
    CONSTRAINT fk_vehicle_valuations_version FOREIGN KEY (version_id) REFERENCES vehicle_versions (id) ON DELETE RESTRICT
);

-- 3.10 quotes
CREATE TABLE quotes (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY,
    number             VARCHAR(15)   NOT NULL,
    status             VARCHAR(12)   NOT NULL,
    producer_id        BIGINT        NOT NULL,
    customer_id        BIGINT        NOT NULL,
    created_at         TIMESTAMPTZ   NOT NULL,
    quote_date         DATE          NOT NULL,
    expires_at         DATE          NOT NULL,
    vehicle_type       VARCHAR(10)   NOT NULL,
    vehicle_year       SMALLINT      NOT NULL,
    version_id         BIGINT        NOT NULL,
    usage_type_code    VARCHAR(20)   NOT NULL,
    plate              CHAR(6)       NOT NULL,
    plan_code          VARCHAR(20)   NOT NULL,
    value_0km          NUMERIC(15,2) NOT NULL,
    vehicle_age        SMALLINT      NOT NULL,
    suggested_amount   NUMERIC(15,2) NOT NULL,
    min_amount         NUMERIC(15,2) NOT NULL,
    max_amount         NUMERIC(15,2) NOT NULL,
    insured_amount     NUMERIC(15,2) NOT NULL,
    plan_rate          NUMERIC(7,4)  NOT NULL,
    zone_code          VARCHAR(10)   NOT NULL,
    zone_factor        NUMERIC(7,4)  NOT NULL,
    usage_factor       NUMERIC(7,4)  NOT NULL,
    vehicle_age_factor NUMERIC(7,4)  NOT NULL,
    driver_age         SMALLINT,
    driver_age_factor  NUMERIC(7,4)  NOT NULL,
    monthly_premium    NUMERIC(15,2) NOT NULL,
    tax_rate           NUMERIC(7,4)  NOT NULL,
    tax_amount         NUMERIC(15,2) NOT NULL,
    total_amount       NUMERIC(15,2) NOT NULL,
    CONSTRAINT pk_quotes PRIMARY KEY (id),
    CONSTRAINT uq_quotes_number UNIQUE (number),
    CONSTRAINT ck_quotes_status CHECK (status IN ('CALCULATED', 'EMITTED', 'EXPIRED')),
    CONSTRAINT ck_quotes_vehicle_type CHECK (vehicle_type IN ('AUTO', 'MOTO', 'CAMIONETA', 'CAMION')),
    CONSTRAINT ck_quotes_plate CHECK (plate ~ '^[A-Z]{3}[0-9]{3}$'),
    CONSTRAINT ck_quotes_insured_amount CHECK (min_amount <= insured_amount AND insured_amount <= max_amount),
    CONSTRAINT ck_quotes_total_amount CHECK (total_amount = monthly_premium + tax_amount),
    CONSTRAINT fk_quotes_producer FOREIGN KEY (producer_id) REFERENCES producers (id) ON DELETE RESTRICT,
    CONSTRAINT fk_quotes_customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE RESTRICT,
    CONSTRAINT fk_quotes_version FOREIGN KEY (version_id) REFERENCES vehicle_versions (id) ON DELETE RESTRICT,
    CONSTRAINT fk_quotes_usage_type FOREIGN KEY (usage_type_code) REFERENCES usage_types (code) ON DELETE RESTRICT,
    CONSTRAINT fk_quotes_plan FOREIGN KEY (plan_code) REFERENCES plans (code) ON DELETE RESTRICT
);

CREATE INDEX ix_quotes_producer_created_at ON quotes (producer_id, created_at DESC);
CREATE INDEX ix_quotes_status_expires_at ON quotes (status, expires_at);

-- 3.11 policies
CREATE TABLE policies (
    id         BIGINT GENERATED ALWAYS AS IDENTITY,
    number     VARCHAR(15) NOT NULL,
    quote_id   BIGINT      NOT NULL,
    status     VARCHAR(10) NOT NULL,
    start_date DATE        NOT NULL,
    end_date   DATE        NOT NULL,
    issued_at  TIMESTAMPTZ NOT NULL,
    issue_date DATE        NOT NULL,
    CONSTRAINT pk_policies PRIMARY KEY (id),
    CONSTRAINT uq_policies_number UNIQUE (number),
    -- E2: como máximo una póliza por cotización. GlobalExceptionHandler reconoce este nombre (03-backend §8).
    CONSTRAINT uq_policies_quote_id UNIQUE (quote_id),
    CONSTRAINT ck_policies_status CHECK (status IN ('ACTIVE', 'EXPIRED')),
    CONSTRAINT ck_policies_end_date CHECK (end_date > start_date),
    CONSTRAINT fk_policies_quote FOREIGN KEY (quote_id) REFERENCES quotes (id) ON DELETE RESTRICT
);

-- 3.12 number_sequences
CREATE TABLE number_sequences (
    sequence_type VARCHAR(3) NOT NULL,
    year          SMALLINT   NOT NULL,
    last_value    INTEGER    NOT NULL,
    CONSTRAINT pk_number_sequences PRIMARY KEY (sequence_type, year),
    CONSTRAINT ck_number_sequences_sequence_type CHECK (sequence_type IN ('COT', 'POL')),
    CONSTRAINT ck_number_sequences_last_value CHECK (last_value >= 0 AND last_value <= 999999)
);
