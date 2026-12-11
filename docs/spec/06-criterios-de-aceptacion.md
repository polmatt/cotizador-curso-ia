# 06 — Criterios de aceptación

> Cada criterio es un caso con datos fijos y un resultado exacto. Se convierte en **al menos un test automático** que lleva su ID. Una etapa está terminada cuando pasan **todos** sus criterios.

---

## 1. Cómo leer este archivo

**Columnas**

| Columna | Significado |
| --- | --- |
| ID | `CA-<ÁREA>-<NN>`. Es estable: no se renumera. Si un criterio se elimina, su ID no se reutiliza. |
| Regla | Regla o sección del [manual funcional](../manual-funcional.md) que verifica |
| Nivel | `UNIT` (JUnit, sin base) · `API` (MockMvc + Testcontainers) · `UI` (test de componente Angular) |

**Precondiciones comunes** (valen para todos los criterios, salvo que el criterio indique otra cosa):

- **Hoy = 20/11/2026 10:00 (hora argentina)**. `MutableClock` en el backend y `vi.setSystemTime` (Vitest) en el frontend.
- Base con los datos de demo y los datos de test ([05-datos-iniciales.md](05-datos-iniciales.md)). Sin cotizaciones, sin pólizas y sin filas en `number_sequences`.
- Petición autenticada como **Ana Torres** (productor 1), con un token vigente. Si un criterio mueve el reloj más de 8 horas, el test obtiene un token nuevo antes de cada petición (salvo CA-AUTH-04, que prueba justamente el vencimiento).

**Entradas con nombre** (`QuoteInput`, 02-api §6.1). Un criterio puede usar una entrada "con" algún cambio.

| Nombre | documentType / Number | vehicleType | year | versionId | usageType | plate | planCode | insuredAmount |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **IN-1** (Ejemplo 1 del manual) | DNI 30123456 (Lucía) | AUTO | 2018 | 5 (Gol Base) | PRIVATE | ABC123 | THIRD_PARTY_FULL | 10800000 |
| **IN-2** (Ejemplo 2 del manual) | CUIT 30-71234567-1 (Transportes del Litoral) | CAMION | 2014 | 41 (Tector Base) | CARGO | TRK456 | RC | 50000000 |

---

## 2. Autenticación — `AUTH`

| ID | Regla | Nivel | Escenario | Resultado esperado |
| --- | --- | --- | --- | --- |
| CA-AUTH-01 | 5.1 | API | `POST /api/auth/login` con `ana.torres@aseguradora.test` / `Demo2026!`. Repetir con el email en mayúsculas `ANA.TORRES@ASEGURADORA.TEST`. | 200 en los dos casos. `producer.id = 1`, `producer.fullName = "Ana Torres"`, `expiresAt = 2026-11-20T18:00:00-03:00`, `token` no vacío. |
| CA-AUTH-02 | 5.1 | API | Login con `ana.torres@aseguradora.test` / `demo2026!` (contraseña en minúscula). | 401 `INVALID_CREDENTIALS`, `message = "Usuario o contraseña incorrectos"`. |
| CA-AUTH-03 | 5.1 | API | Login con `nadie@aseguradora.test` / `Demo2026!`. | 401 `INVALID_CREDENTIALS` con el **mismo** mensaje que CA-AUTH-02. |
| CA-AUTH-04 | 5.1 | API | Sobre un endpoint protegido: `GET /api/auth/me` y, desde la etapa 5, también `GET /api/quotes`. (a) Petición sin `Authorization`. (b) Token obtenido a las 10:00; reloj a las 17:59:59 → petición con ese token. (c) El mismo token con el reloj a las 18:00:01. | (a) 401 `UNAUTHENTICATED`. (b) 200. (c) 401 `UNAUTHENTICATED`. |

---

## 3. Cliente — `CLI`

| ID | Regla | Nivel | Escenario | Resultado esperado |
| --- | --- | --- | --- | --- |
| CA-CLI-01 | C1, C2 | API | `GET /api/customers?documentType=DNI&documentNumber=30123456` | 200. `customerType = PERSON`, `firstName = "Lucía"`, `lastName = "Fernández"`, `birthDate = 2004-03-15`, `age = 22`, `businessName = null`, `location = { name: "CABA", province: "CABA", zoneCode: "ZONA_1" }`. |
| CA-CLI-02 | C2, C4 | API | `GET /api/customers?documentType=CUIT&documentNumber=30-71234567-1` | 200. `customerType = COMPANY`, `businessName = "Transportes del Litoral S.A."`, `documentNumber = "30712345671"`, `firstName`, `lastName`, `birthDate` y `age` en `null`, `location.zoneCode = "ZONA_5"`. |
| CA-CLI-03 | C4 | API | CUIT `30712345671` (sin guiones) | 200, el mismo cliente que CA-CLI-02 (`id = 5`). |
| CA-CLI-04 | C4 | API | CUIT `30-71234567-2` (dígito verificador incorrecto) | 400 `INVALID_DOCUMENT`, `message = "El número de documento no es válido"`. |
| CA-CLI-05 | C4 | API | CUIT `3071234567` (10 dígitos) y CUIT `30-7123456-71` (guiones mal ubicados) | 400 `INVALID_DOCUMENT` en los dos casos. |
| CA-CLI-06 | C3 | API | DNI `123456` (6 dígitos), `123456789` (9), `30.123.456` (con puntos) y `3012345A` | 400 `INVALID_DOCUMENT` en los cuatro casos. |
| CA-CLI-07 | C3 | API | DNI `8765432` (7 dígitos) | 200, Jorge Pereyra, `age = 72`, `zoneCode = "ZONA_7"`. |
| CA-CLI-08 | C1 | API | DNI `11111111` (formato válido, no existe) | 404 `CUSTOMER_NOT_FOUND`, `message = "Cliente no encontrado"`. |
| CA-CLI-09 | C1 | API | CUIT `20-12345678-6` (dígito verificador válido, no existe) | 404 `CUSTOMER_NOT_FOUND`. |
| CA-CLI-10 | C5 | API | Tomás Medina (DNI 45123456, nacido el 21/11/2008, 17 años). (a) `GET /api/customers`. (b) `POST /api/quotes/calculate` con IN-1 y DNI 45123456. (c) `POST /api/quotes` con lo mismo. | (a) 200 con `age = 17`. (b) y (c) 422 `CUSTOMER_UNDERAGE`, `message = "El cliente debe ser mayor de 18 años"`. (c) no crea ninguna fila en `quotes`. |
| CA-CLI-11 | C5, 7.6 | API | Sofía Acosta (DNI 44987654, nacida el 20/11/2008: cumple 18 hoy). `POST /api/quotes/calculate` con IN-1, DNI 44987654 y `planCode = RC`. | 200. `driverAge = 18`, `driverAgeFactor = 1.3000`, `zoneCode = ZONA_1`, `monthlyPremium = 18532.80`, `taxAmount = 3891.89`, `totalAmount = 22424.69`. |
| CA-CLI-12 | C5 | API | Reloj en **21/11/2026**. Tomás Medina con IN-1 y DNI 45123456. | 200 (ya tiene 18). `driverAge = 18`, `driverAgeFactor = 1.3000`, `zoneCode = ZONA_2`. |
| CA-CLI-13 | C7 | API | Raúl Benítez (DNI 20111222, Mar del Plata). `GET /api/customers`. | 200. `location.name = "Mar del Plata"`, `location.zoneCode = "ZONA_6"`, `age = 66`. El cálculo se verifica en CA-CALC-07. |
| CA-CLI-14 | C4 | UNIT | `DocumentValidator.isValidCuit(…)` con `20000000010`, `20-00000001-5` y `20000000019` (para el prefijo `2000000001` el dígito calculado da 10) | `false` en todos los casos. Y `isValidCuit("30709876542") = true`. |

---

## 4. Vehículo y catálogos — `VEH`

| ID | Regla | Nivel | Escenario | Resultado esperado |
| --- | --- | --- | --- | --- |
| CA-VEH-01 | V1 | API | `GET /api/catalog/vehicle-types` | `[AUTO "Auto", MOTO "Moto", CAMIONETA "Camioneta", CAMION "Camión"]`, en ese orden. |
| CA-VEH-02 | V3 | API | (a) `GET /api/catalog/years`. (b) Reloj en 01/01/2027, mismo endpoint. | (a) 17 elementos: `2026, 2025, …, 2010`. (b) 18 elementos: el primero es `2027` y el último `2010`. |
| CA-VEH-03 | V3 | API | `POST /api/quotes/calculate` con IN-1 y `year = 2009`; repetir con `year = 2027`. | 400 `VALIDATION_ERROR` con `fields = [{ field: "year", code: "INVALID_VALUE" }]` en los dos casos. |
| CA-VEH-04 | V4 | API | `GET /api/catalog/brands` con (a) AUTO 2017, (b) CAMIONETA 2015, (c) MOTO 2020 y (d) CAMION 2026. | (a) `[Fiat, Toyota, Volkswagen]`. (b) `[Ford, Toyota, Volkswagen]`. (c) `[Honda, Motomel, Yamaha]`. (d) `[Iveco, Mercedes-Benz, Scania]`. |
| CA-VEH-05 | V4 | API | `GET /api/catalog/models` con (a) AUTO 2017 Volkswagen (2), (b) AUTO 2018 Volkswagen, (c) AUTO 2017 Fiat (3) y (d) AUTO 2018 Fiat. | (a) `[Gol]`. (b) `[Gol, Polo]`. (c) `[Argo]`. (d) `[Argo, Cronos]`. |
| CA-VEH-06 | V4 | API | `GET /api/catalog/models` con CAMIONETA Ford (7), años 2021 y 2022. | 2021 → `[Ranger]`. 2022 → `[Maverick, Ranger]`. |
| CA-VEH-07 | V4 | API | `GET /api/catalog/versions?modelId=3` (Gol) | `[{ id: 5, name: "Base" }, { id: 6, name: "Full" }]`. |
| CA-VEH-08 | V4 | API | (a) `GET /api/valuations?versionId=7&year=2017` (Polo, disponible desde 2018). (b) `POST /api/quotes/calculate` con IN-1, `versionId = 7` y `year = 2017`. | 422 `VEHICLE_NOT_AVAILABLE` en los dos casos. |
| CA-VEH-09 | V4 | API | `POST /api/quotes/calculate` con IN-1 y `vehicleType = MOTO` (la versión 5 es un AUTO). | 422 `VEHICLE_NOT_AVAILABLE`. |
| CA-VEH-10 | V5 | API | `GET /api/catalog/usage-types` para cada tipo. | AUTO → `[PRIVATE, COMMERCIAL, TAXI, DELIVERY]`. MOTO → `[PRIVATE, COMMERCIAL, DELIVERY]`. CAMIONETA → `[PRIVATE, COMMERCIAL, CARGO, AGRICULTURAL, DELIVERY]`. CAMION → `[PRIVATE, COMMERCIAL, CARGO, PASSENGER, AGRICULTURAL]`. |
| CA-VEH-11 | V5 | API | `POST /api/quotes/calculate`: Lucía, MOTO, 2024, versión 13 (Wave 110 Base), `usageType = TAXI`, ABC123, RC, 2250000. | 422 `USAGE_NOT_ALLOWED`. |
| CA-VEH-12 | V6 | API | IN-1 con `plate = "abc123"`. (a) Cotizar. (b) Guardar. | (a) 200 con `vehicle.plate = "ABC123"`. (b) 201, y en la base `quotes.plate = 'ABC123'`. |
| CA-VEH-13 | V6 | API | IN-1 con `plate` = `AB123CD`, `ABC12`, `123ABC` y `ABC 123`. | 400 `VALIDATION_ERROR` con `fields = [{ field: "plate", code: "INVALID_PLATE", message: "La patente debe tener el formato ABC123" }]` en los cuatro casos. |
| CA-VEH-14 | V6 | API | IN-1 con `plate = ""` y después sin el campo `plate`. | 400 `VALIDATION_ERROR` con `fields = [{ field: "plate", code: "REQUIRED", message: "Completá este campo" }]`. |

---

## 5. Suma asegurada — `SUM`

| ID | Regla | Nivel | Escenario | Resultado esperado |
| --- | --- | --- | --- | --- |
| CA-SUM-01 | S1–S4 | API | `GET /api/valuations?versionId=5&year=2018` (Gol Base, Ejemplo 1) | `vehicleAge = 8`, `value0km = 18000000.00`, `suggestedAmount = 10800000.00`, `minAmount = 8640000.00`, `maxAmount = 12960000.00`. |
| CA-SUM-02 | S2, S3 | API | `versionId=41&year=2014` (Tector Base, Ejemplo 2) | `vehicleAge = 12`, `suggestedAmount = 44000000.00`, `minAmount = 35200000.00`, `maxAmount = 52800000.00`. |
| CA-SUM-03 | S2 (piso del 30 %) | UNIT | `ValuationCalculator` con valor 0 km 22.000.000 (Etios Base) y años 2013, 2012 y 2010. | 2013 (13 años, 35 %) → sugerido 7.700.000, mín. 6.160.000, máx. 9.240.000. 2012 (14 años, 30 %) → 6.600.000 / 5.280.000 / 7.920.000. 2010 (16 años: daría 20 %, pero aplica el piso) → 6.600.000 / 5.280.000 / 7.920.000. |
| CA-SUM-04 | S3, S4 | API | `versionId=14&year=2024` (Wave 110 Full, valor 0 km 2.875.000) | `vehicleAge = 2`. Sugerido: 2.875.000 × 0,90 = 2.587.500 → **2.588.000**. Mínimo: 2.588.000 × 0,80 = 2.070.400 → **2.070.000**. Máximo: 2.588.000 × 1,20 = 3.105.600 → **3.106.000**. (Si el rango se calculara sobre el sugerido sin redondear, daría 2.070.000 / 3.105.000: es la decisión P1.) |
| CA-SUM-05 | S2 | API | `versionId=7&year=2026` (Polo Base, 0 km) | `vehicleAge = 0`, `suggestedAmount = 28000000.00`, `minAmount = 22400000.00`, `maxAmount = 33600000.00`. |
| CA-SUM-06 | S5 | API | IN-1 con `insuredAmount = 8640000` y después con `12960000` (los extremos). | 200 en los dos casos. |
| CA-SUM-07 | S5 | API | IN-1 con `insuredAmount = 8639999` y después con `12960001`. | 422 `INSURED_AMOUNT_OUT_OF_RANGE`, `message = "La suma asegurada debe estar entre $ 8.640.000 y $ 12.960.000"` en los dos casos. |
| CA-SUM-08 | S6 | API | (a) `GET /api/valuations?versionId=901&year=2020` (versión de test sin valuación). (b) `POST /api/quotes/calculate` con IN-1, `versionId = 901` y `year = 2020`. | 422 `NO_VALUATION`, `message = "No hay valuación disponible para este vehículo"` en los dos casos. |
| CA-SUM-09 | S2, decisión 31 | API | Reloj en **01/01/2027**. `versionId=5&year=2018`. | `vehicleAge = 9`, `suggestedAmount = 9900000.00`, `minAmount = 7920000.00`, `maxAmount = 11880000.00`. |

---

## 6. Plan — `PLAN`

| ID | Regla | Nivel | Escenario | Resultado esperado |
| --- | --- | --- | --- | --- |
| CA-PLAN-01 | P1, P2 | API | `GET /api/catalog/plans` | 3 planes en este orden: `RC` (`monthlyRate 0.0010`, "Daños a terceros"), `THIRD_PARTY_FULL` (`0.0025`), `ALL_RISK` (`0.0045`), con los nombres y descripciones de 05-datos §5. El endpoint no acepta un filtro por tipo de vehículo. |
| CA-PLAN-02 | P2 | API | IN-2 con `planCode = ALL_RISK` (camión con Todo riesgo). | 200. `planRate = 0.0045`, `monthlyPremium = 371250.00`, `taxAmount = 77962.50`, `totalAmount = 449212.50`. |
| CA-PLAN-03 | P1 | API | IN-1 sin `planCode`; después con `planCode = "GOLD"`. | 400 `VALIDATION_ERROR`. Sin plan: `fields = [{ field: "planCode", code: "REQUIRED" }]`. Con GOLD: `fields = [{ field: "planCode", code: "INVALID_VALUE" }]`. |

---

## 7. Cálculo del precio — `CALC`

Todos los casos de esta sección son `POST /api/quotes/calculate` (nivel API), salvo que se indique otra cosa. La suma asegurada es la sugerida, salvo en CA-CALC-02. En las tablas, "Paso" es el `amount` del `breakdown` (redondeado solo para mostrar).

### CA-CALC-01 — Ejemplo 1 del manual · Regla 7.7 · API

Entrada: **IN-1**. Lucía Fernández (22 años, CABA), VW Gol Base 2018, Particular, Terceros completo, 10.800.000.

| Paso | Operando | Paso (amount) |
| --- | --- | --- |
| PLAN_BASE | 0.0025 | 27000.00 |
| ZONE | 1.2000 | 32400.00 |
| USAGE | 1.0000 | 32400.00 |
| VEHICLE_AGE | 1.1000 | 35640.00 |
| DRIVER_AGE | 1.3000 | 46332.00 |

**Esperado:** `monthlyPremium = 46332.00`, `taxRate = 0.2100`, `taxAmount = 9729.72`, `totalAmount = 56061.72`, `vehicleAge = 8`, `driverAge = 22`.

### CA-CALC-02 — Ejemplo 2 del manual (empresa, suma ajustada) · Reglas 7.7, S5 · API

Entrada: **IN-2**. Transportes del Litoral (CUIT, Rosario), Iveco Tector Base 2014, Transporte de carga, RC. Suma ajustada a 50.000.000 (rango 35.200.000 a 52.800.000).

| Paso | Operando | Paso (amount) |
| --- | --- | --- |
| PLAN_BASE | 0.0010 | 50000.00 |
| ZONE | 1.1000 | 55000.00 |
| USAGE | 1.2500 | 68750.00 |
| VEHICLE_AGE | 1.2000 | 82500.00 |
| DRIVER_AGE | 1.0000 | 82500.00 |

**Esperado:** `monthlyPremium = 82500.00`, `taxAmount = 17325.00`, `totalAmount = 99825.00`, `driverAge = null`, `driverAgeFactor = 1.0000`.

### CA-CALC-03 — Zona 7, edad 70+, Todo riesgo, versión Full · Reglas 7.3–7.6 · API

Entrada: Jorge Pereyra (DNI 8765432, 72 años, Mendoza), AUTO 2020, versión **4** (Corolla Full, 0 km 43.700.000), PRIVATE, `JPR720`, ALL_RISK, **30590000** (sugerido: 43.700.000 × 0,70).

| Paso | Operando | Paso (amount) |
| --- | --- | --- |
| PLAN_BASE | 0.0045 | 137655.00 |
| ZONE | 0.9500 | 130772.25 |
| USAGE | 1.0000 | 130772.25 |
| VEHICLE_AGE | 1.1000 | 143849.48 |
| DRIVER_AGE | 1.1500 | 165426.90 |

Valor sin redondear: 165426.89625. **Esperado:** `monthlyPremium = 165426.90`, `taxAmount = 34739.65`, `totalAmount = 200166.55`.

### CA-CALC-04 — Redondeo de 0,005 hacia arriba · Regla 7.1 · API

Entrada: Martín Gómez (DNI 35987654, 27 años, Quilmes), AUTO 2013, versión **1** (Etios Base), COMMERCIAL, `MGZ013`, THIRD_PARTY_FULL, **7700000** (sugerido con 13 años: 35 %).

| Paso | Operando | Paso (amount) |
| --- | --- | --- |
| PLAN_BASE | 0.0025 | 19250.00 |
| ZONE | 1.1500 | 22137.50 |
| USAGE | 1.1000 | 24351.25 |
| VEHICLE_AGE | 1.2000 | 29221.50 |
| DRIVER_AGE | 1.1500 | 33604.73 |

Valor sin redondear: **33604.725** (termina exactamente en 5). **Esperado:** `monthlyPremium = 33604.73` (con redondeo bancario `HALF_EVEN` daría 33604.72), `taxAmount = 7056.99`, `totalAmount = 40661.72`.

### CA-CALC-05 — Redondeo solo al final · Regla 7.1 · API

Entrada: Martín Gómez, AUTO 2021, versión **1** (Etios Base), PRIVATE, `MGZ021`, THIRD_PARTY_FULL, **16500000** (sugerido con 5 años: 75 %).

| Paso | Operando | Paso (amount) |
| --- | --- | --- |
| PLAN_BASE | 0.0025 | 41250.00 |
| ZONE | 1.1500 | 47437.50 |
| USAGE | 1.0000 | 47437.50 |
| VEHICLE_AGE | 1.0500 | 49809.38 |
| DRIVER_AGE | 1.1500 | 57280.78 |

Valor sin redondear: 57280.78125. **Esperado:** `monthlyPremium = 57280.78`, `taxAmount = 12028.96`, `totalAmount = 69309.74`.
Si se redondeara en cada paso, daría 49809.38 × 1,15 = 57280.787 → **57280.79** (incorrecto). El último `amount` del desglose (57280.78) no es igual a 49809.38 × 1,15: es lo esperado (decisión P3).

### CA-CALC-06 — Empresa, uso agrícola, camioneta · Reglas 7.4, 7.6 · API

Entrada: Agro Pampa S.R.L. (CUIT 30-70987654-2, La Plata), CAMIONETA 2016, versión **25** (Hilux Base), AGRICULTURAL, `AGP016`, THIRD_PARTY_FULL, **27500000** (sugerido; rango 22.000.000 a 33.000.000).

| Paso | Operando | Paso (amount) |
| --- | --- | --- |
| PLAN_BASE | 0.0025 | 68750.00 |
| ZONE | 1.1000 | 75625.00 |
| USAGE | 1.0500 | 79406.25 |
| VEHICLE_AGE | 1.1000 | 87346.88 |
| DRIVER_AGE | 1.0000 | 87346.88 |

Valor sin redondear: 87346.875. **Esperado:** `monthlyPremium = 87346.88`, `taxAmount = 18342.84`, `totalAmount = 105689.72`, `driverAge = null`.

### CA-CALC-07 — Zona 6, edad 60–69, moto delivery · Reglas C7, 7.3, 7.6 · API

Entrada: Raúl Benítez (DNI 20111222, 66 años, Mar del Plata; dato de test), MOTO 2024, versión **14** (Wave 110 Full), DELIVERY, `RBZ024`, RC, **2588000** (sugerido, ver CA-SUM-04).

| Paso | Operando | Paso (amount) |
| --- | --- | --- |
| PLAN_BASE | 0.0010 | 2588.00 |
| ZONE | 1.0000 | 2588.00 |
| USAGE | 1.3000 | 3364.40 |
| VEHICLE_AGE | 1.0000 | 3364.40 |
| DRIVER_AGE | 1.0500 | 3532.62 |

**Esperado:** `zoneCode = ZONA_6`, `monthlyPremium = 3532.62`, `taxAmount = 741.85`, `totalAmount = 4274.47`.

### CA-CALC-08 — Vehículo 0 km, edad 30–59 · Reglas 7.5, 7.6 · API

Entrada: Carolina Ruiz (DNI 25456789, 45 años, Córdoba), AUTO 2026, versión **7** (Polo Base), PRIVATE, `CRZ026`, ALL_RISK, **28000000**.

| Paso | Operando | Paso (amount) |
| --- | --- | --- |
| PLAN_BASE | 0.0045 | 126000.00 |
| ZONE | 1.0500 | 132300.00 |
| USAGE | 1.0000 | 132300.00 |
| VEHICLE_AGE | 1.0000 | 132300.00 |
| DRIVER_AGE | 1.0000 | 132300.00 |

**Esperado:** `vehicleAge = 0`, `monthlyPremium = 132300.00`, `taxAmount = 27783.00`, `totalAmount = 160083.00`.

### Tramos de factores y persistencia

| ID | Regla | Nivel | Escenario | Resultado esperado |
| --- | --- | --- | --- | --- |
| CA-CALC-09 | 7.6 | UNIT | Factor de edad del conductor (`@ParameterizedTest`) para 18, 24, 25, 29, 30, 59, 60, 69, 70, 95 y empresa. | 1.30, 1.30, 1.15, 1.15, 1.00, 1.00, 1.05, 1.05, 1.15, 1.15 y 1.00. |
| CA-CALC-10 | 7.5 | UNIT | Factor de antigüedad para 0, 2, 3, 5, 6, 10, 11 y 16 años. | 1.00, 1.00, 1.05, 1.05, 1.10, 1.10, 1.20 y 1.20. |
| CA-CALC-11 | 5.2, Q1 | API | `POST /api/quotes/calculate` con IN-1. Después `GET /api/quotes`. Después `POST /api/quotes` con IN-1. | El calculate da 200. El listado devuelve `[]` y `number_sequences` no tiene filas (cotizar no guarda ni consume números). El guardado da `COT-2026-000001`. |

---

## 8. Cotización — `COT`

| ID | Regla | Nivel | Escenario | Resultado esperado |
| --- | --- | --- | --- | --- |
| CA-COT-01 | Q3, Q6, Q7, 5.2 | API | `POST /api/quotes` con IN-1 a las 10:00 del 20/11/2026. | 201, `Location: /api/quotes/COT-2026-000001`. `number = "COT-2026-000001"`, `status = CALCULATED`, `createdAt = 2026-11-20T10:00:00-03:00`, `quoteDate = 2026-11-20`, `expiresAt = 2026-12-05`, `policyNumber = null`, `totalAmount = 56061.72`. En la base, `producer_id = 1`. |
| CA-COT-02 | Q1, 7.1 | API | (a) `POST /api/quotes` con IN-1 e `insuredAmount = 13000000`. (b) IN-1 con campos extra `"monthlyPremium": 1, "totalAmount": 1`. | (a) 422 `INSURED_AMOUNT_OUT_OF_RANGE`, 0 filas en `quotes` y sin filas en `number_sequences`. (b) 201 con `monthlyPremium = 46332.00` y `totalAmount = 56061.72`: el backend ignora los precios recibidos y recalcula. |
| CA-COT-03 | Q2 | API | Guardar IN-1 (`COT-2026-000001`). Cambiar en la base `zones.factor` de ZONA_1 a `1.5000`. (a) `GET /api/quotes/COT-2026-000001`. (b) `POST /api/quotes/calculate` con IN-1. *(Restaurar 1.2000 al terminar.)* | (a) Sin cambios: `zoneFactor = 1.2000`, `monthlyPremium = 46332.00`, `totalAmount = 56061.72`. (b) Usa la tarifa nueva: `zoneFactor = 1.5000`, `monthlyPremium = 57915.00`, `taxAmount = 12162.15`, `totalAmount = 70077.15`. |
| CA-COT-04 | Q4 | API | `PUT`, `PATCH` y `DELETE` sobre `/api/quotes/COT-2026-000001`. | 405 `METHOD_NOT_ALLOWED` en los tres casos. La cotización no cambia. |
| CA-COT-05 | Q5 | API | Ana guarda IN-1 (`COT-2026-000001`). (a) Diego hace `GET /api/quotes/COT-2026-000001`. (b) Ana hace `GET /api/quotes/COT-2026-999999`. | 404 `QUOTE_NOT_FOUND`, `message = "Cotización no encontrada"` en los dos casos (misma respuesta). |
| CA-COT-06 | Q5, Q7, 5.5, P8 | API | 10:00 Ana guarda IN-1. 10:30 Diego guarda IN-2. 11:00 Ana guarda IN-1 con `plate = XYZ789`. Después, `GET /api/quotes` como Ana y como Diego. | Números: `COT-2026-000001` (Ana), `000002` (Diego), `000003` (Ana): el correlativo es compartido. Ana ve `[COT-2026-000003, COT-2026-000001]`, en ese orden. Diego ve `[COT-2026-000002]`. |
| CA-COT-07 | Q7 | API | `number_sequences` con (`COT`, 2026, 57). (a) Reloj en 31/12/2026 23:59 (hora argentina, que ya es 01/01/2027 02:59 UTC): guardar IN-1. (b) Reloj en 01/01/2027 00:01: guardar IN-1. | (a) `COT-2026-000058`, `quoteDate = 2026-12-31`, `expiresAt = 2027-01-15`. (b) `COT-2027-000001`. *(En 2027 el Gol 2018 tiene 9 años; IN-1 sigue dentro del rango 7.920.000–11.880.000.)* |
| CA-COT-08 | Q7 | API | 10 peticiones `POST /api/quotes` con IN-1 lanzadas al mismo tiempo. | 10 respuestas 201 con números distintos que son exactamente `COT-2026-000001` a `COT-2026-000010`. `number_sequences` (`COT`, 2026) = 10. |
| CA-COT-09 | Q3, 8.1, D10 | API | Reloj en 05/11/2026: guardar IN-1 (`expiresAt = 2026-11-20`). Reloj en 20/11/2026: `GET` del detalle. | `status = CALCULATED` (el día de vencimiento todavía es válido). |
| CA-COT-10 | Q3, 8.1 | API | Reloj en 04/11/2026: guardar IN-1 (`expiresAt = 2026-11-19`). Reloj en 20/11/2026: `GET` del detalle. | `status = EXPIRED`, y en la base `quotes.status = 'EXPIRED'`. |
| CA-COT-11 | 8.1, D12 | API | Mismo escenario que CA-COT-10, pero se consulta `GET /api/quotes` (listado) y no el detalle. | El elemento tiene `status = EXPIRED` y en la base quedó `EXPIRED`. |
| CA-COT-12 | 8.1 | API | Reloj en 01/11/2026: guardar IN-1 (vence el 16/11). Reloj en 05/11/2026: emitir con `startDate = 2026-11-05`. Reloj en 20/11/2026: `GET` del detalle y del listado. | `status = EMITTED` en los dos (una emitida nunca vence). |
| CA-COT-13 | 5.3 | API | Guardar IN-1. `GET` del detalle. Emitir con `startDate = 2026-11-20`. `GET` del detalle de nuevo. | Primero `policyNumber = null`. Después `status = EMITTED` y `policyNumber = "POL-2026-000001"`. |

---

## 9. Emisión de póliza — `EMI`

Salvo que se indique otra cosa: Ana guardó IN-1 a las 10:00 del 20/11/2026 (`COT-2026-000001`) y emite a las 11:00.

| ID | Regla | Nivel | Escenario | Resultado esperado |
| --- | --- | --- | --- | --- |
| CA-EMI-01 | E1, E5, E7, E8, E9 | API | `POST /api/quotes/COT-2026-000001/policy` con `startDate = 2026-11-20`. Después, `GET` de la cotización. | 201, `Location: /api/policies/POL-2026-000001`. `number = "POL-2026-000001"`, `status = ACTIVE`, `startDate = 2026-11-20`, `endDate = 2027-11-20`, `issuedAt = 2026-11-20T11:00:00-03:00`, `quoteNumber = "COT-2026-000001"`. La cotización queda en `EMITTED` con `policyNumber = "POL-2026-000001"`. |
| CA-EMI-02 | E6 | API | Igual que CA-EMI-01; comparar la póliza con la cotización. | `insuredAmount = 10800000.00`, `plan.code = THIRD_PARTY_FULL`, `monthlyPremium = 46332.00`, `taxAmount = 9729.72`, `totalAmount = 56061.72`, iguales a la cotización. `vehicle.plate = "ABC123"` y `customer.id = 1`. |
| CA-EMI-03 | E4, E5 | API | `startDate = 2026-12-20` (hoy + 30 días). | 201, `endDate = 2027-12-20`, `status = ACTIVE`. |
| CA-EMI-04 | E4 | API | (a) `startDate = 2026-11-19` (ayer). (b) `startDate = 2026-12-21` (hoy + 31). (c) Sin `startDate`. | (a) y (b): 422 `INVALID_START_DATE`, `message = "La fecha de inicio debe estar entre hoy y los próximos 30 días"`. (c) 400 `VALIDATION_ERROR` con `fields = [{ field: "startDate", code: "REQUIRED" }]`. En los tres casos la cotización sigue `CALCULATED` y no se crea ninguna póliza. |
| CA-EMI-05 | E2 | API | Emitir con `startDate = 2026-11-20` (OK). Volver a emitir la misma cotización. | Segunda respuesta: 409 `QUOTE_ALREADY_EMITTED`, `message = "Esta cotización ya fue emitida (póliza POL-2026-000001)"`. Hay **1** fila en `policies`. |
| CA-EMI-06 | E2 | API | Dos `POST …/policy` simultáneos (con `CountDownLatch`) sobre `COT-2026-000001`. | Una respuesta 201 y otra 409 `QUOTE_ALREADY_EMITTED`. Hay 1 fila en `policies` y `number_sequences` (`POL`, 2026) = 1. |
| CA-EMI-07 | E3, 8.1 | API | Reloj en 04/11/2026: guardar IN-1 (vence el 19/11). Reloj en 20/11/2026: emitir con `startDate = 2026-11-20`. | 422 `QUOTE_EXPIRED`, `message = "La cotización está vencida. Generá una nueva"`. En la base, la cotización queda `EXPIRED` (el cambio de estado no se revierte). No hay pólizas ni fila (`POL`, 2026). |
| CA-EMI-08 | E1, Q3 | API | Reloj en 05/11/2026: guardar IN-1 (vence el 20/11). Reloj en 20/11/2026: emitir con `startDate = 2026-11-20`. | 201 (último día de vigencia). |
| CA-EMI-09 | E10, Q5 | API | Ana emite `COT-2026-000001` (`POL-2026-000001`). (a) Diego hace `POST /api/quotes/COT-2026-000001/policy`. (b) Diego hace `GET /api/policies/POL-2026-000001`. (c) Ana hace `GET /api/policies/POL-2026-999999`. | (a) 404 `QUOTE_NOT_FOUND`. (b) y (c) 404 `POLICY_NOT_FOUND`, `message = "Póliza no encontrada"`. |
| CA-EMI-10 | E9 | API | `number_sequences` con (`POL`, 2026, 12). Reloj en 28/12/2026: guardar IN-1 (`COT-2026-000001`, vence el 12/01/2027). Reloj en 01/01/2027 09:00: emitir con `startDate = 2027-01-01`. | `POL-2027-000001` (el año es el de **emisión**), `endDate = 2028-01-01`. |
| CA-EMI-11 | E5, P4 | UNIT | `PolicyTerm.endDate(start)` con `2026-11-20` y con `2028-02-29`. | `2027-11-20` y `2029-02-28`. |

---

## 10. Estados de la póliza — `POL`

| ID | Regla | Nivel | Escenario | Resultado esperado |
| --- | --- | --- | --- | --- |
| CA-POL-01 | 8.2, D10 | API | Emitir `COT-2026-000001` con `startDate = 2026-11-20` (fin 20/11/2027). (a) Reloj en 20/11/2027 (token nuevo): `GET /api/policies/POL-2026-000001`. (b) Reloj en 21/11/2027. | (a) `status = ACTIVE` (el día de fin todavía es válido). (b) `status = EXPIRED`, y en la base `policies.status = 'EXPIRED'`. |
| CA-POL-02 | 8.2 | API | Emitir con `startDate = 2026-12-20` (futura). `GET` el mismo 20/11/2026. | `status = ACTIVE`. |

---

## 11. Interfaz — `UI`

Tests de componente con Vitest (Angular `TestBed` + `HttpTestingController` + harnesses de Angular Material). Las respuestas HTTP se simulan con los JSON de 02-api.

| ID | Regla | Pantalla | Escenario | Resultado esperado |
| --- | --- | --- | --- | --- |
| CA-UI-01 | 5.1 | Ingreso | (a) Responder 401 `INVALID_CREDENTIALS` al login. (b) Responder 200. | (a) Se ve "Usuario o contraseña incorrectos" y la ruta sigue en `/login`. (b) La sesión queda guardada en `AuthStore` y se navega a `/quotes`. |
| CA-UI-02 | C1, 5.2 | Nueva cotización | DNI 11111111 → Buscar → responder 404 `CUSTOMER_NOT_FOUND`. | Se ve "Cliente no encontrado". Los controles de los bloques Vehículo y Plan están deshabilitados. |
| CA-UI-03 | C6 | Nueva cotización | DNI 30123456 → Buscar → responder con Lucía (CA-CLI-01). | Se ven "Lucía", "Fernández", "15/03/2004", "22", el email, el teléfono, el domicilio, "CABA" y "CABA". Ninguno de esos datos está en un `input` editable. El bloque Vehículo se habilita. |
| CA-UI-04 | C5 | Nueva cotización | DNI 45123456 → responder con Tomás (`age = 17`). | Se ve "El cliente debe ser mayor de 18 años". Los bloques Vehículo y Plan están deshabilitados. |
| CA-UI-05 | V4, P12 | Nueva cotización | Elegir AUTO / 2018 / Volkswagen / Polo / Base / Particular / ABC123 (con la valuación cargada). (a) Cambiar el año a 2017. (b) Desde el estado inicial, cambiar el tipo a MOTO. | (a) Marca, Modelo, Versión y Suma asegurada vacías; Tipo, Tipo de uso y Patente conservan su valor; se vuelven a pedir las marcas con `year=2017`. (b) Marca, Modelo, Versión, Tipo de uso y Suma asegurada vacíos; Año y Patente conservan su valor; se piden los usos con `vehicleType=MOTO`. |
| CA-UI-06 | S1, S5 | Nueva cotización | Elegir Gol Base 2018 → responder la valuación de CA-SUM-01. Después escribir 13.000.000 en la suma asegurada. | Se ve "Mínimo $ 8.640.000 · Máximo $ 12.960.000" y la suma vale 10.800.000. Con 13.000.000: "La suma asegurada debe estar entre $ 8.640.000 y $ 12.960.000" y Cotizar queda deshabilitado. |
| CA-UI-07 | 5.2, Q1 | Nueva cotización | (a) Formulario vacío. (b) Completar IN-1. (c) Cotizar → responder CA-CALC-01. (d) Cambiar la patente a ABC124. | (a) Cotizar deshabilitado y Guardar no visible. (b) Cotizar habilitado. (c) Se ve el desglose con las filas y valores del manual 7.7 (`$ 27.000,00` … `$ 46.332,00`, Impuestos `$ 9.729,72`, Total `$ 56.061,72`) y Guardar está visible. (d) El desglose desaparece y Guardar deja de verse. |
| CA-UI-08 | 5.2, Q1 | Nueva cotización | Desde (c) de CA-UI-07, clic en Guardar → responder 201 `COT-2026-000001`. | El cuerpo del `POST /api/quotes` es igual al del `POST /api/quotes/calculate`. Aviso (snackbar) "Cotización COT-2026-000001 guardada" y navegación a `/quotes/COT-2026-000001`. |
| CA-UI-09 | E1, 5.3 | Detalle de cotización | Responder el detalle con `status` = (a) `CALCULATED`, (b) `EMITTED` con `policyNumber = POL-2026-000001`, (c) `EXPIRED`. | (a) Emitir póliza habilitado. (b) Deshabilitado, y se ve "POL-2026-000001" como enlace a `/policies/POL-2026-000001`. (c) Deshabilitado. |
| CA-UI-10 | E4, E2 | Diálogo Emitir | Abrir el diálogo (hoy 20/11/2026). Clic en Confirmar dos veces seguidas, con la primera petición todavía pendiente. | Fecha por defecto 20/11/2026, mínimo del datepicker 20/11/2026 y máximo 20/12/2026. Se envía **una sola** petición `POST …/policy` (el botón se deshabilita al primer clic). |
| CA-UI-11 | 5.3, 5.4, E2 | Diálogo Emitir | (a) Responder 201 `POL-2026-000001`. (b) Responder 409 `QUOTE_ALREADY_EMITTED`. | (a) Aviso (snackbar) "Póliza POL-2026-000001 emitida correctamente" y navegación a `/policies/POL-2026-000001`. (b) Se ve "Esta cotización ya fue emitida (póliza POL-2026-000001)" dentro del diálogo; al cerrarlo, se vuelve a pedir el detalle. |
| CA-UI-12 | 5.5 | Mis cotizaciones | (a) Responder la lista de 02-api §6.6. (b) Clic en la fila. (c) Responder `[]`. | (a) Una fila: `COT-2026-000001` · `20/11/2026` · `Lucía Fernández` · `Auto · Volkswagen Gol` · `Terceros completo` · `$ 56.061,72` · `Calculada`. (b) Navega a `/quotes/COT-2026-000001`. (c) Se ve "Todavía no tenés cotizaciones". |
| CA-UI-13 | V6 | Nueva cotización | Escribir `abc123` en Patente. Después, escribir `ab1` y salir del campo. | El control vale `ABC123`. Con `AB1`: "La patente debe tener el formato ABC123". |
| CA-UI-14 | 9 | Nueva cotización | Entrar al campo Patente y salir sin escribir. | "Completá este campo". |
| CA-UI-15 | C3, C4 | Nueva cotización | (a) CUIT `30-71234567-2` → Buscar. (b) DNI `30123456` → Buscar. | (a) "El número de documento no es válido" y **ninguna** petición HTTP. (b) Una petición `GET /api/customers?documentType=DNI&documentNumber=30123456`. |
| CA-UI-16 | 9 | Ingreso y encabezado | (a) Abrir `/login`. (b) Ingresar y ver el encabezado. (c) Mirar el título del documento. | (a) La tarjeta de ingreso muestra el título de la aplicación del manual §9. (b) El encabezado muestra ese mismo título y lleva a `/quotes`. (c) `document.title` es ese mismo título. |

---

## 12. Resumen

| Área | Criterios | UNIT | API | UI |
| --- | --- | --- | --- | --- |
| AUTH | 4 | 0 | 4 | 0 |
| CLI | 14 | 1 | 13 | 0 |
| VEH | 14 | 0 | 14 | 0 |
| SUM | 9 | 1 | 8 | 0 |
| PLAN | 3 | 0 | 3 | 0 |
| CALC | 11 | 2 | 9 | 0 |
| COT | 13 | 0 | 13 | 0 |
| EMI | 11 | 1 | 10 | 0 |
| POL | 2 | 0 | 2 | 0 |
| UI | 16 | 0 | 0 | 16 |
| **Total** | **97** | **5** | **76** | **16** |

**Definición de terminado** para cada etapa de desarrollo:

1. Todos los criterios de la etapa (README §6) tienen al menos un test con su ID en el nombre.
2. `mvn verify` y `ng test --watch=false` pasan sin errores.
3. Ningún test fue desactivado (`@Disabled`, `xit`) para llegar al punto 2.
