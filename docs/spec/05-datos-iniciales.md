# 05 — Datos iniciales

> Fuente: `relevamiento.md` §3 y §4. Los ids son **fijos**: los criterios de aceptación los usan. Todos los datos son ficticios.

| Sección | Migración Flyway |
| --- | --- |
| §1 Productores, §4 Clientes | `V4__demo_users_and_customers.sql` |
| §2 Zonas, §5 Planes, §6 Usos, §7 Factores | `V2__tariffs.sql` |
| §3 Ubicaciones, §8 Catálogo | `V3__catalog.sql` |
| §9 Datos solo para tests | `src/test/resources/db/testdata/V1000__test_data.sql` |

---

## 1. Productores (`producers`)

| id | full_name | email | Contraseña de demo | license_number |
| --- | --- | --- | --- | --- |
| 1 | Ana Torres | ana.torres@aseguradora.test | `Demo2026!` | 12345 |
| 2 | Diego Sosa | diego.sosa@aseguradora.test | `Demo2026!` | 67890 |

El script guarda el **hash BCrypt** (costo 10) de la contraseña, generado al escribir la migración con `BCryptPasswordEncoder`. La contraseña en claro no aparece en el SQL.

---

## 2. Zonas (`zones`)

| code | name | factor |
| --- | --- | --- |
| ZONA_1 | CABA | 1.2000 |
| ZONA_2 | Gran Buenos Aires | 1.1500 |
| ZONA_3 | La Plata | 1.1000 |
| ZONA_4 | Córdoba Capital | 1.0500 |
| ZONA_5 | Rosario | 1.1000 |
| ZONA_6 | Interior de Buenos Aires | 1.0000 |
| ZONA_7 | Interior del país | 0.9500 |

---

## 3. Ubicaciones (`locations`)

| id | province | name | zone_code |
| --- | --- | --- | --- |
| 1 | CABA | CABA | ZONA_1 |
| 2 | Buenos Aires | Quilmes | ZONA_2 |
| 3 | Buenos Aires | La Matanza | ZONA_2 |
| 4 | Buenos Aires | San Isidro | ZONA_2 |
| 5 | Buenos Aires | La Plata | ZONA_3 |
| 6 | Buenos Aires | Mar del Plata | ZONA_6 |
| 7 | Córdoba | Córdoba | ZONA_4 |
| 8 | Córdoba | Villa María | ZONA_7 |
| 9 | Santa Fe | Rosario | ZONA_5 |
| 10 | Mendoza | Mendoza | ZONA_7 |

---

## 4. Clientes (`customers`)

Edad al 20/11/2026, la fecha fija de los criterios.

| id | Documento | Tipo | Nombre / Razón social | Nacimiento | Edad | location_id | Zona |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | DNI 30123456 | PERSON | Lucía Fernández | 2004-03-15 | 22 | 1 (CABA) | ZONA_1 |
| 2 | DNI 35987654 | PERSON | Martín Gómez | 1999-07-02 | 27 | 2 (Quilmes) | ZONA_2 |
| 3 | DNI 25456789 | PERSON | Carolina Ruiz | 1981-05-10 | 45 | 7 (Córdoba) | ZONA_4 |
| 4 | DNI 8765432 | PERSON | Jorge Pereyra | 1954-02-08 | 72 | 10 (Mendoza) | ZONA_7 |
| 5 | CUIT 30712345671 | COMPANY | Transportes del Litoral S.A. | — | — | 9 (Rosario) | ZONA_5 |
| 6 | CUIT 30709876542 | COMPANY | Agro Pampa S.R.L. | — | — | 5 (La Plata) | ZONA_3 |

Los CUIT se guardan sin guiones. Los dos tienen dígito verificador válido.

**Datos de contacto** (ficticios; el relevamiento los menciona sin detallarlos)

| id | email | phone | address | postal_code |
| --- | --- | --- | --- | --- |
| 1 | lucia.fernandez@correo.test | 11 4555-0101 | Av. Corrientes 1234, piso 3 A | C1043 |
| 2 | martin.gomez@correo.test | 11 4555-0102 | Mitre 567 | B1878 |
| 3 | carolina.ruiz@correo.test | 351 455-0103 | Bv. San Juan 890 | X5000 |
| 4 | jorge.pereyra@correo.test | 261 455-0104 | San Martín 1500 | M5500 |
| 5 | contacto@transporteslitoral.test | 341 455-0105 | Av. Pellegrini 2500 | S2000 |
| 6 | administracion@agropampa.test | 221 455-0106 | Calle 7 n.º 1020 | B1900 |

---

## 5. Planes (`plans`)

| code | name | description | monthly_rate | display_order |
| --- | --- | --- | --- | --- |
| RC | RC — Responsabilidad civil | Daños a terceros | 0.0010 | 1 |
| THIRD_PARTY_FULL | Terceros completo | RC + robo e incendio totales y parciales + destrucción total + granizo + cristales | 0.0025 | 2 |
| ALL_RISK | Todo riesgo | Terceros completo + daños parciales al propio vehículo | 0.0045 | 3 |

---

## 6. Tipos de uso

**`usage_types`**

| code | name | factor | display_order |
| --- | --- | --- | --- |
| PRIVATE | Particular | 1.0000 | 1 |
| COMMERCIAL | Comercial | 1.1000 | 2 |
| TAXI | Taxi / remís | 1.4000 | 3 |
| CARGO | Transporte de carga | 1.2500 | 4 |
| PASSENGER | Transporte de pasajeros | 1.3500 | 5 |
| AGRICULTURAL | Agrícola | 1.0500 | 6 |
| DELIVERY | Delivery | 1.3000 | 7 |

**`usage_type_vehicle_types`** (17 filas)

| usage_type_code | AUTO | MOTO | CAMIONETA | CAMION |
| --- | --- | --- | --- | --- |
| PRIVATE | ✓ | ✓ | ✓ | ✓ |
| COMMERCIAL | ✓ | ✓ | ✓ | ✓ |
| TAXI | ✓ | | | |
| CARGO | | | ✓ | ✓ |
| PASSENGER | | | | ✓ |
| AGRICULTURAL | | | ✓ | ✓ |
| DELIVERY | ✓ | ✓ | ✓ | |

---

## 7. Factores y parámetros

**`vehicle_age_factors`**

| id | min_age | max_age | factor |
| --- | --- | --- | --- |
| 1 | 0 | 2 | 1.0000 |
| 2 | 3 | 5 | 1.0500 |
| 3 | 6 | 10 | 1.1000 |
| 4 | 11 | NULL | 1.2000 |

**`driver_age_factors`**

| id | min_age | max_age | factor |
| --- | --- | --- | --- |
| 1 | 18 | 24 | 1.3000 |
| 2 | 25 | 29 | 1.1500 |
| 3 | 30 | 59 | 1.0000 |
| 4 | 60 | 69 | 1.0500 |
| 5 | 70 | NULL | 1.1500 |

**`tariff_parameters`**

| key | value |
| --- | --- |
| TAX_RATE | 0.2100 |
| COMPANY_DRIVER_FACTOR | 1.0000 |

---

## 8. Catálogo de vehículos

### 8.1. `brands`

| id | name |
| --- | --- |
| 1 | Toyota |
| 2 | Volkswagen |
| 3 | Fiat |
| 4 | Honda |
| 5 | Yamaha |
| 6 | Motomel |
| 7 | Ford |
| 8 | Mercedes-Benz |
| 9 | Iveco |
| 10 | Scania |

### 8.2. `vehicle_models`, `vehicle_versions` y `vehicle_valuations`

Cada modelo tiene dos versiones: **Base** (`id = 2 × model_id − 1`, `display_order 1`) y **Full** (`id = 2 × model_id`, `display_order 2`). Valor 0 km Full = Base × 1,15 (relevamiento §4.4). Las 48 versiones tienen valuación.

| model_id | Tipo | brand_id | Modelo | Desde | Versión Base (id · valor 0 km) | Versión Full (id · valor 0 km) |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | AUTO | 1 Toyota | Etios | 2010 | 1 · 22.000.000 | 2 · 25.300.000 |
| 2 | AUTO | 1 Toyota | Corolla | 2010 | 3 · 38.000.000 | 4 · 43.700.000 |
| 3 | AUTO | 2 Volkswagen | Gol | 2010 | 5 · 18.000.000 | 6 · 20.700.000 |
| 4 | AUTO | 2 Volkswagen | Polo | **2018** | 7 · 28.000.000 | 8 · 32.200.000 |
| 5 | AUTO | 3 Fiat | Cronos | **2018** | 9 · 25.000.000 | 10 · 28.750.000 |
| 6 | AUTO | 3 Fiat | Argo | 2010 | 11 · 23.000.000 | 12 · 26.450.000 |
| 7 | MOTO | 4 Honda | Wave 110 | 2010 | 13 · 2.500.000 | 14 · 2.875.000 |
| 8 | MOTO | 4 Honda | CB 250 Twister | 2010 | 15 · 7.000.000 | 16 · 8.050.000 |
| 9 | MOTO | 5 Yamaha | YBR 125 | 2010 | 17 · 4.000.000 | 18 · 4.600.000 |
| 10 | MOTO | 5 Yamaha | FZ 25 | 2010 | 19 · 7.500.000 | 20 · 8.625.000 |
| 11 | MOTO | 6 Motomel | Blitz 110 | 2010 | 21 · 1.800.000 | 22 · 2.070.000 |
| 12 | MOTO | 6 Motomel | Skua 250 | 2010 | 23 · 4.500.000 | 24 · 5.175.000 |
| 13 | CAMIONETA | 1 Toyota | Hilux | 2010 | 25 · 55.000.000 | 26 · 63.250.000 |
| 14 | CAMIONETA | 1 Toyota | SW4 | 2010 | 27 · 70.000.000 | 28 · 80.500.000 |
| 15 | CAMIONETA | 7 Ford | Ranger | 2010 | 29 · 52.000.000 | 30 · 59.800.000 |
| 16 | CAMIONETA | 7 Ford | Maverick | **2022** | 31 · 45.000.000 | 32 · 51.750.000 |
| 17 | CAMIONETA | 2 Volkswagen | Amarok | 2010 | 33 · 60.000.000 | 34 · 69.000.000 |
| 18 | CAMIONETA | 2 Volkswagen | Saveiro | 2010 | 35 · 26.000.000 | 36 · 29.900.000 |
| 19 | CAMION | 8 Mercedes-Benz | Accelo | 2010 | 37 · 85.000.000 | 38 · 97.750.000 |
| 20 | CAMION | 8 Mercedes-Benz | Atego | 2010 | 39 · 120.000.000 | 40 · 138.000.000 |
| 21 | CAMION | 9 Iveco | Tector | 2010 | 41 · 110.000.000 | 42 · 126.500.000 |
| 22 | CAMION | 9 Iveco | Daily | 2010 | 43 · 70.000.000 | 44 · 80.500.000 |
| 23 | CAMION | 10 Scania | Serie P | 2010 | 45 · 150.000.000 | 46 · 172.500.000 |
| 24 | CAMION | 10 Scania | Serie R | 2010 | 47 · 210.000.000 | 48 · 241.500.000 |

Columna "Desde" = `available_from_year`. En negrita, los modelos que sirven para probar el filtro por año (V4).

---

## 9. Datos solo para tests

Se cargan **solo** en el perfil `test` (decisión D15). No forman parte de la demo. Usan ids desde 901 para no chocar con los de demo.

### 9.1. Clientes

| id | Documento | Nombre | Nacimiento | Edad al 20/11/2026 | location_id | Para probar |
| --- | --- | --- | --- | --- | --- | --- |
| 901 | DNI 44987654 | Sofía Acosta | 2008-11-20 | **18** (cumple ese día) | 1 (CABA) | C5: borde, cumple 18 hoy → puede cotizar |
| 902 | DNI 45123456 | Tomás Medina | 2008-11-21 | **17** (cumple 18 al día siguiente) | 3 (La Matanza) | C5: menor de edad |
| 903 | DNI 20111222 | Raúl Benítez | 1960-01-10 | 66 | 6 (Mar del Plata) | C7: ZONA_6 · factor de edad 60–69 |

Contacto: `sofia.acosta@correo.test`, `tomas.medina@correo.test`, `raul.benitez@correo.test`; teléfono `11 4555-09xx` (xx = id − 900); domicilio `Calle Falsa 1xx`; código postal `C1043` (901, CABA), `B1754` (902, La Matanza) y `B7600` (903, Mar del Plata).

### 9.2. Versión sin valuación

| Tabla | Fila |
| --- | --- |
| `vehicle_versions` | id **901**, model_id 1 (Toyota Etios), name `XLS (sin valuación)`, display_order 3 |
| `vehicle_valuations` | **Ninguna fila** para la versión 901 |

Sirve para probar la regla S6.

### 9.3. Cotizaciones y pólizas

No se precargan. Cada test crea las que necesita por la API, moviendo el `MutableClock` a la fecha indicada en el criterio (03-backend §9).
