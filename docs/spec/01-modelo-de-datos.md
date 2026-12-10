# 01 — Modelo de datos

> Base de datos PostgreSQL 16. El esquema lo crea Flyway (ver §4); Hibernate solo **valida** (`spring.jpa.hibernate.ddl-auto=validate`).

---

## 1. Convenciones

- Tablas y columnas en inglés, `snake_case` y en plural (`quotes`, `vehicle_models`).
- Claves primarias: `id BIGINT GENERATED ALWAYS AS IDENTITY`, salvo en las tablas de códigos (`zones`, `plans`, `usage_types`), que usan el código como PK.
- Importes: `NUMERIC(15,2)`. Tasas y factores: `NUMERIC(7,4)`.
- Fechas sin hora: `DATE`. Instantes: `TIMESTAMPTZ`.
- Los enums se guardan como `VARCHAR` con un `CHECK` (no se usan tipos `ENUM` de PostgreSQL).
- Todas las claves foráneas tienen `ON DELETE RESTRICT` (no se borra nada desde el sistema).

**Enums**

| Enum | Valores |
| --- | --- |
| `vehicle_type` | `AUTO`, `MOTO`, `CAMIONETA`, `CAMION` |
| `document_type` | `DNI`, `CUIT` |
| `customer_type` | `PERSON`, `COMPANY` |
| `quote_status` | `CALCULATED`, `EMITTED`, `EXPIRED` |
| `policy_status` | `ACTIVE`, `EXPIRED` |
| `sequence_type` | `COT`, `POL` |

---

## 2. Diagrama

```mermaid
erDiagram
    producers ||--o{ quotes : crea
    customers ||--o{ quotes : "se cotiza para"
    locations ||--o{ customers : vive
    zones ||--o{ locations : agrupa
    brands ||--o{ vehicle_models : tiene
    vehicle_models ||--o{ vehicle_versions : tiene
    vehicle_versions ||--o| vehicle_valuations : "valor 0 km"
    vehicle_versions ||--o{ quotes : cotizada
    usage_types ||--o{ usage_type_vehicle_types : "permitido en"
    usage_types ||--o{ quotes : uso
    plans ||--o{ quotes : plan
    quotes ||--o| policies : "emite (máx. 1)"
```

Tablas sin relaciones: `vehicle_age_factors`, `driver_age_factors`, `tariff_parameters`, `number_sequences`.

---

## 3. Tablas

### 3.1. `producers`

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `id` | BIGINT | PK |
| `full_name` | VARCHAR(100) | NOT NULL |
| `email` | VARCHAR(150) | NOT NULL, UNIQUE (se guarda en minúsculas) |
| `password_hash` | VARCHAR(100) | NOT NULL — BCrypt (costo 10) |
| `license_number` | VARCHAR(20) | NOT NULL — matrícula |

### 3.2. `zones`

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `code` | VARCHAR(10) | PK (`ZONA_1` … `ZONA_7`) |
| `name` | VARCHAR(50) | NOT NULL |
| `factor` | NUMERIC(7,4) | NOT NULL, `> 0` |

### 3.3. `locations`

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `id` | BIGINT | PK |
| `province` | VARCHAR(50) | NOT NULL |
| `name` | VARCHAR(80) | NOT NULL — localidad |
| `zone_code` | VARCHAR(10) | NOT NULL, FK → `zones.code` (regla C7) |

UNIQUE (`province`, `name`).

### 3.4. `customers`

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `id` | BIGINT | PK |
| `document_type` | VARCHAR(4) | NOT NULL, CHECK `document_type` |
| `document_number` | VARCHAR(11) | NOT NULL — **normalizado**: solo dígitos, sin guiones |
| `customer_type` | VARCHAR(10) | NOT NULL, CHECK `customer_type` |
| `first_name` | VARCHAR(60) | NULL — solo `PERSON` |
| `last_name` | VARCHAR(60) | NULL — solo `PERSON` |
| `birth_date` | DATE | NULL — solo `PERSON` |
| `business_name` | VARCHAR(120) | NULL — solo `COMPANY` |
| `email` | VARCHAR(150) | NOT NULL |
| `phone` | VARCHAR(30) | NOT NULL |
| `address` | VARCHAR(150) | NOT NULL |
| `postal_code` | VARCHAR(10) | NOT NULL |
| `location_id` | BIGINT | NOT NULL, FK → `locations.id` |

- UNIQUE (`document_type`, `document_number`).
- CHECK (regla C2): `(document_type = 'DNI' AND customer_type = 'PERSON' AND first_name, last_name, birth_date NOT NULL AND business_name IS NULL)` o `(document_type = 'CUIT' AND customer_type = 'COMPANY' AND business_name NOT NULL AND first_name, last_name, birth_date IS NULL)`.
- CHECK de formato: DNI `^[0-9]{7,8}$`; CUIT `^[0-9]{11}$`. El dígito verificador del CUIT se valida en la aplicación.

### 3.5. `usage_types`

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `code` | VARCHAR(20) | PK |
| `name` | VARCHAR(50) | NOT NULL — texto para la pantalla |
| `factor` | NUMERIC(7,4) | NOT NULL, `> 0` |
| `display_order` | SMALLINT | NOT NULL |

### 3.6. `usage_type_vehicle_types`

Qué usos se permiten para cada tipo de vehículo (regla V5).

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `usage_type_code` | VARCHAR(20) | FK → `usage_types.code` |
| `vehicle_type` | VARCHAR(10) | CHECK `vehicle_type` |

PK (`usage_type_code`, `vehicle_type`).

### 3.7. `plans`

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `code` | VARCHAR(20) | PK (`RC`, `THIRD_PARTY_FULL`, `ALL_RISK`) |
| `name` | VARCHAR(50) | NOT NULL |
| `description` | VARCHAR(200) | NOT NULL — qué cubre |
| `monthly_rate` | NUMERIC(7,4) | NOT NULL, `> 0` — 0,25 % se guarda como `0.0025` |
| `display_order` | SMALLINT | NOT NULL |

### 3.8. Tablas de tarifas

**`vehicle_age_factors`** (manual 7.5)

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `id` | BIGINT | PK |
| `min_age` | SMALLINT | NOT NULL, `>= 0` |
| `max_age` | SMALLINT | NULL = sin tope ("11 años o más") |
| `factor` | NUMERIC(7,4) | NOT NULL |

**`driver_age_factors`** (manual 7.6, solo personas físicas)

Misma estructura que `vehicle_age_factors`. El tramo "Empresa (CUIT)" no está acá: va en `tariff_parameters`.

**`tariff_parameters`**

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `key` | VARCHAR(40) | PK |
| `value` | NUMERIC(7,4) | NOT NULL |

Claves: `TAX_RATE` (`0.2100`) y `COMPANY_DRIVER_FACTOR` (`1.0000`).

Los rangos de edad de las dos tablas de factores no se superponen. La aplicación busca la fila con `min_age <= edad AND (max_age IS NULL OR edad <= max_age)`.

### 3.9. Catálogo de vehículos

**`brands`**

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `id` | BIGINT | PK |
| `name` | VARCHAR(50) | NOT NULL, UNIQUE |

Una marca puede tener modelos de varios tipos (por ejemplo, Toyota tiene autos y camionetas).

**`vehicle_models`**

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `id` | BIGINT | PK |
| `brand_id` | BIGINT | NOT NULL, FK → `brands.id` |
| `vehicle_type` | VARCHAR(10) | NOT NULL, CHECK `vehicle_type` |
| `name` | VARCHAR(50) | NOT NULL |
| `available_from_year` | SMALLINT | NOT NULL, `>= 2010` |

UNIQUE (`brand_id`, `vehicle_type`, `name`). Un modelo está disponible para el año `Y` si `available_from_year <= Y <= año actual` (regla V4).

**`vehicle_versions`**

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `id` | BIGINT | PK |
| `model_id` | BIGINT | NOT NULL, FK → `vehicle_models.id` |
| `name` | VARCHAR(50) | NOT NULL (`Base`, `Full`) |
| `display_order` | SMALLINT | NOT NULL |

**`vehicle_valuations`**

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `version_id` | BIGINT | PK, FK → `vehicle_versions.id` |
| `value_0km` | NUMERIC(15,2) | NOT NULL, `> 0` |

Es una tabla aparte para que una versión pueda **no tener valuación** (regla S6). Un único valor 0 km por versión (decisión 35 del relevamiento).

### 3.10. `quotes`

Una fila por cotización guardada. Guarda los datos de entrada y **todos los valores usados en el cálculo** (regla Q2), así que nunca se recalcula a partir de las tarifas vigentes. No tiene columnas que se actualicen salvo `status` (regla Q4).

| Columna | Tipo | Restricciones | Nota |
| --- | --- | --- | --- |
| `id` | BIGINT | PK | |
| `number` | VARCHAR(15) | NOT NULL, UNIQUE | `COT-2026-000001` (Q7) |
| `status` | VARCHAR(12) | NOT NULL, CHECK `quote_status` | |
| `producer_id` | BIGINT | NOT NULL, FK → `producers.id` | Q6 |
| `customer_id` | BIGINT | NOT NULL, FK → `customers.id` | |
| `created_at` | TIMESTAMPTZ | NOT NULL | Instante en que se guardó |
| `quote_date` | DATE | NOT NULL | Fecha (hora argentina) de `created_at`: la fecha de cálculo |
| `expires_at` | DATE | NOT NULL | `quote_date + 15 días` (Q3) |
| `vehicle_type` | VARCHAR(10) | NOT NULL, CHECK `vehicle_type` | |
| `vehicle_year` | SMALLINT | NOT NULL | Año de fabricación (V2) |
| `version_id` | BIGINT | NOT NULL, FK → `vehicle_versions.id` | Define marca y modelo |
| `usage_type_code` | VARCHAR(20) | NOT NULL, FK → `usage_types.code` | |
| `plate` | CHAR(6) | NOT NULL, CHECK `^[A-Z]{3}[0-9]{3}$` | V6 |
| `plan_code` | VARCHAR(20) | NOT NULL, FK → `plans.code` | P1 |
| `value_0km` | NUMERIC(15,2) | NOT NULL | Snapshot |
| `vehicle_age` | SMALLINT | NOT NULL | Snapshot |
| `suggested_amount` | NUMERIC(15,2) | NOT NULL | Snapshot S2 |
| `min_amount` | NUMERIC(15,2) | NOT NULL | Snapshot S3 |
| `max_amount` | NUMERIC(15,2) | NOT NULL | Snapshot S3 |
| `insured_amount` | NUMERIC(15,2) | NOT NULL, CHECK `min_amount <= insured_amount <= max_amount` | S5 |
| `plan_rate` | NUMERIC(7,4) | NOT NULL | Snapshot |
| `zone_code` | VARCHAR(10) | NOT NULL | Snapshot (sin FK: es histórico) |
| `zone_factor` | NUMERIC(7,4) | NOT NULL | Snapshot |
| `usage_factor` | NUMERIC(7,4) | NOT NULL | Snapshot |
| `vehicle_age_factor` | NUMERIC(7,4) | NOT NULL | Snapshot |
| `driver_age` | SMALLINT | NULL | NULL para empresas |
| `driver_age_factor` | NUMERIC(7,4) | NOT NULL | Snapshot (1,00 para empresas) |
| `monthly_premium` | NUMERIC(15,2) | NOT NULL | |
| `tax_rate` | NUMERIC(7,4) | NOT NULL | Snapshot (`0.2100`) |
| `tax_amount` | NUMERIC(15,2) | NOT NULL | |
| `total_amount` | NUMERIC(15,2) | NOT NULL, CHECK `= monthly_premium + tax_amount` | |

Índices: (`producer_id`, `created_at DESC`) para "Mis cotizaciones"; (`status`, `expires_at`) para el paso a vencida.

> V7 (un solo vehículo por cotización) se cumple por diseño: los datos del vehículo son columnas de `quotes`, no una tabla hija.

### 3.11. `policies`

| Columna | Tipo | Restricciones | Nota |
| --- | --- | --- | --- |
| `id` | BIGINT | PK | |
| `number` | VARCHAR(15) | NOT NULL, UNIQUE | `POL-2026-000001` (E9) |
| `quote_id` | BIGINT | NOT NULL, **UNIQUE**, FK → `quotes.id` | E2: como máximo una póliza por cotización |
| `status` | VARCHAR(10) | NOT NULL, CHECK `policy_status` | |
| `start_date` | DATE | NOT NULL | E4 |
| `end_date` | DATE | NOT NULL, CHECK `end_date > start_date` | E5: `start_date + 1 año` |
| `issued_at` | TIMESTAMPTZ | NOT NULL | Instante de emisión |
| `issue_date` | DATE | NOT NULL | Fecha (hora argentina) de `issued_at`; define el año del número |

La póliza **no copia** condiciones ni precios: los toma de su cotización, que es inmutable (regla E6). El productor de la póliza es el de su cotización (E10).

### 3.12. `number_sequences`

Correlativos de las reglas Q7 y E9.

| Columna | Tipo | Restricciones |
| --- | --- | --- |
| `sequence_type` | VARCHAR(3) | CHECK `sequence_type` |
| `year` | SMALLINT | NOT NULL |
| `last_value` | INTEGER | NOT NULL, `>= 0`, `<= 999999` |

PK (`sequence_type`, `year`). Las filas se crean solas la primera vez que se usa un año (ver 03-backend §7.2). El seed no carga ninguna.

---

## 4. Migraciones (Flyway)

Ubicación: `backend/src/main/resources/db/migration`.

| Archivo | Contenido |
| --- | --- |
| `V1__schema.sql` | Todas las tablas, restricciones e índices de este documento |
| `V2__tariffs.sql` | `zones`, `plans`, `usage_types`, `usage_type_vehicle_types`, `vehicle_age_factors`, `driver_age_factors`, `tariff_parameters` |
| `V3__catalog.sql` | `locations`, `brands`, `vehicle_models`, `vehicle_versions`, `vehicle_valuations` |
| `V4__demo_users_and_customers.sql` | `producers` y `customers` de demo |

Datos solo para tests: `backend/src/test/resources/db/testdata/V1000__test_data.sql`. Se suma con `spring.flyway.locations=classpath:db/migration,classpath:db/testdata` en el perfil `test`. El contenido está en [05-datos-iniciales.md](05-datos-iniciales.md) §9.

Reglas:

- Una migración ya aplicada **no se edita**: los cambios van en una nueva `V5__…`.
- Los ids del seed son explícitos (`OVERRIDING SYSTEM VALUE`) para que los criterios puedan referenciarlos. Al terminar cada script se reinician las identidades por encima del máximo cargado (`ALTER TABLE … ALTER COLUMN id RESTART WITH …`).
