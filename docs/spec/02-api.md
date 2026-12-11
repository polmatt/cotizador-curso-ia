# 02 — Contrato de la API

> **Contrato único** entre backend y frontend. El backend lo implementa y el frontend lo consume. Si un campo no está acá, no existe. Si hay que cambiar algo, primero se cambia este archivo.

Los ejemplos usan los datos del **Ejemplo 1** del manual (Lucía Fernández, VW Gol Base 2018, Terceros completo) con "hoy" = 20/11/2026.

---

## 1. Convenciones

| Tema | Regla |
| --- | --- |
| Base URL | `/api` (en desarrollo, el proxy de Angular redirige `/api` a `http://localhost:8080`) |
| Formato | JSON UTF-8. `Content-Type: application/json` |
| Autenticación | `Authorization: Bearer <token>` en todos los endpoints, salvo `POST /api/auth/login` |
| Nombres de campos | `camelCase` en inglés |
| Importes | Número con 2 decimales: `56061.72` |
| Tasas y factores | Número con 4 decimales: `0.0025`, `1.2000` |
| Fechas | `"2026-11-20"`. Fecha y hora: `"2026-11-20T10:00:00-03:00"` |
| Campos nulos | Se envían como `null` (no se omiten) |
| Campos desconocidos en el request | Se ignoran |
| Métodos no definidos | `405 METHOD_NOT_ALLOWED`. No hay `PUT`, `PATCH` ni `DELETE` en ningún recurso (reglas Q4 y C6). |

---

## 2. Errores

### 2.1. Formato

Todas las respuestas de error tienen la misma forma:

```json
{
  "code": "INSURED_AMOUNT_OUT_OF_RANGE",
  "message": "La suma asegurada debe estar entre $ 8.640.000 y $ 12.960.000",
  "fields": []
}
```

| Campo | Descripción |
| --- | --- |
| `code` | Código estable. **Los tests verifican el `code`**; el frontend decide con el `code`. |
| `message` | Texto listo para mostrar. Cuando el manual lo define (sección 9), es **exactamente** ese texto. |
| `fields` | Errores por campo (solo en `VALIDATION_ERROR`). Si no hay, es `[]`. Cada elemento: `{ "field": "plate", "code": "INVALID_PLATE", "message": "La patente debe tener el formato ABC123" }`. Si un campo tiene `REQUIRED`, ese es su **único** error (un campo vacío no informa además errores de formato). No se repiten elementos iguales. |

### 2.2. Errores por campo (`fields[].code`)

| Código | Mensaje | Cuándo |
| --- | --- | --- |
| `REQUIRED` | Completá este campo | Campo obligatorio ausente, vacío o con solo espacios |
| `INVALID_DOCUMENT` | El número de documento no es válido | DNI o CUIT con formato incorrecto (C3, C4) |
| `INVALID_PLATE` | La patente debe tener el formato ABC123 | Patente que no cumple `^[A-Za-z]{3}[0-9]{3}$` (V6) |
| `INVALID_VALUE` | Valor no válido | Código inexistente (plan, uso, tipo), año fuera de rango o importe con más de 2 decimales. *Mensaje técnico.* |

### 2.3. Catálogo de códigos de error

| Código | HTTP | Mensaje | Regla |
| --- | --- | --- | --- |
| `VALIDATION_ERROR` | 400 | Hay datos inválidos *(técnico; el detalle va en `fields`)* | — |
| `INVALID_DOCUMENT` | 400 | El número de documento no es válido | C3, C4 |
| `INVALID_CREDENTIALS` | 401 | Usuario o contraseña incorrectos | 5.1 |
| `UNAUTHENTICATED` | 401 | Sesión inválida o vencida *(técnico)* | 5.1 |
| `CUSTOMER_NOT_FOUND` | 404 | Cliente no encontrado | C1 |
| `QUOTE_NOT_FOUND` | 404 | Cotización no encontrada | Q5 |
| `POLICY_NOT_FOUND` | 404 | Póliza no encontrada | E10 |
| `METHOD_NOT_ALLOWED` | 405 | Operación no permitida *(técnico)* | Q4 |
| `QUOTE_ALREADY_EMITTED` | 409 | Esta cotización ya fue emitida (póliza `[número]`) | E2 |
| `CUSTOMER_UNDERAGE` | 422 | El cliente debe ser mayor de 18 años | C5 |
| `VEHICLE_NOT_AVAILABLE` | 422 | El vehículo no está disponible para el tipo y año elegidos *(técnico)* | V4 |
| `USAGE_NOT_ALLOWED` | 422 | El tipo de uso no está permitido para el tipo de vehículo *(técnico)* | V5 |
| `NO_VALUATION` | 422 | No hay valuación disponible para este vehículo | S6 |
| `INSURED_AMOUNT_OUT_OF_RANGE` | 422 | La suma asegurada debe estar entre $ `[mínimo]` y $ `[máximo]` | S5 |
| `QUOTE_EXPIRED` | 422 | La cotización está vencida. Generá una nueva | E3 |
| `INVALID_START_DATE` | 422 | La fecha de inicio debe estar entre hoy y los próximos 30 días | E4 |
| `NOT_FOUND` | 404 | Recurso no encontrado *(técnico)* | — |
| `UNSUPPORTED_MEDIA_TYPE` | 415 | Formato de la petición no soportado *(técnico)* | — |
| `INTERNAL_ERROR` | 500 | Ocurrió un error inesperado *(técnico)* | — |

- Los mensajes marcados *(técnico)* no figuran en el manual porque la interfaz no permite llegar a esa situación. Solo aparecen si alguien llama a la API directamente.
- En `INSURED_AMOUNT_OUT_OF_RANGE`, los importes se formatean con separador de miles `.` y sin decimales: `$ 8.640.000`.
- En `QUOTE_ALREADY_EMITTED`, `[número]` es el número de la póliza existente: `Esta cotización ya fue emitida (póliza POL-2026-000001)`.

---

## 3. Autenticación

### `POST /api/auth/login`

Sin token. El email no distingue mayúsculas de minúsculas.

**Request**

```json
{ "email": "ana.torres@aseguradora.test", "password": "Demo2026!" }
```

**200 OK**

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9…",
  "expiresAt": "2026-11-20T18:00:00-03:00",
  "producer": {
    "id": 1,
    "fullName": "Ana Torres",
    "email": "ana.torres@aseguradora.test",
    "licenseNumber": "12345"
  }
}
```

**Errores:** `401 INVALID_CREDENTIALS` si el email no existe **o** la contraseña es incorrecta (mismo mensaje en los dos casos). `400 VALIDATION_ERROR` si falta algún campo.

### `GET /api/auth/me`

Devuelve el objeto `producer` (mismo formato que en el login) del productor identificado por el token (`sub`), leído de la base. El frontend no lo usa: el productor sale de la sesión guardada en `AuthStore` (04 §3).

**Errores:** `401 UNAUTHENTICATED` si no hay token, si es inválido o está vencido, o si el productor del `sub` no existe.

---

## 4. Clientes

### `GET /api/customers?documentType={DNI|CUIT}&documentNumber={número}`

Busca un cliente por documento (regla C1). El CUIT se acepta con o sin guiones (`30-71234567-1` o `30712345671`).

**200 OK — persona física**

```json
{
  "id": 1,
  "documentType": "DNI",
  "documentNumber": "30123456",
  "customerType": "PERSON",
  "firstName": "Lucía",
  "lastName": "Fernández",
  "businessName": null,
  "birthDate": "2004-03-15",
  "age": 22,
  "email": "lucia.fernandez@correo.test",
  "phone": "11 4555-0101",
  "address": "Av. Corrientes 1234, piso 3 A",
  "postalCode": "C1043",
  "location": { "id": 1, "name": "CABA", "province": "CABA", "zoneCode": "ZONA_1" }
}
```

**200 OK — empresa:** igual, con `customerType: "COMPANY"`, `businessName` completo y `firstName`, `lastName`, `birthDate` y `age` en `null`. `documentNumber` se devuelve normalizado (`"30712345671"`).

- `age` se calcula a la fecha de hoy. Un menor de edad **se devuelve igual** (200). El bloqueo lo hace el frontend y, al cotizar o guardar, el backend (regla C5).

**Errores:**

| Caso | Respuesta |
| --- | --- |
| Falta `documentType` o `documentNumber`, o viene vacío | `400 VALIDATION_ERROR`, el campo con `REQUIRED` |
| `documentType` distinto de `DNI` o `CUIT` (distingue mayúsculas: `dni` no es válido) | `400 VALIDATION_ERROR`, `documentType` con `INVALID_VALUE` |
| Formato inválido (C3, C4, incluye dígito verificador del CUIT) | `400 INVALID_DOCUMENT` |
| Formato válido pero no existe | `404 CUSTOMER_NOT_FOUND` |

`CustomerResponse` es el objeto de arriba y se reutiliza en cotizaciones y pólizas.

---

## 5. Catálogos

Todos devuelven `200` con un array, ya filtrado y ordenado. Si los filtros no tienen resultados, devuelven `[]`. Si falta un parámetro obligatorio, `400 VALIDATION_ERROR`.

| Endpoint | Parámetros | Respuesta | Orden | Regla |
| --- | --- | --- | --- | --- |
| `GET /api/catalog/vehicle-types` | — | `[{ "code": "AUTO", "name": "Auto" }, …]` | AUTO, MOTO, CAMIONETA, CAMION | V1 |
| `GET /api/catalog/years` | — | `[2026, 2025, …, 2010]` | Descendente, de hoy a 2010 | V3 |
| `GET /api/catalog/brands` | `vehicleType`, `year` | `[{ "id": 2, "name": "Volkswagen" }, …]` — marcas con al menos un modelo de ese tipo disponible ese año | Alfabético | V4 |
| `GET /api/catalog/models` | `vehicleType`, `year`, `brandId` | `[{ "id": 3, "name": "Gol" }, …]` — modelos con `available_from_year <= year` | Alfabético | V4 |
| `GET /api/catalog/versions` | `modelId` | `[{ "id": 5, "name": "Base" }, { "id": 6, "name": "Full" }]` | `display_order` | V4 |
| `GET /api/catalog/usage-types` | `vehicleType` | `[{ "code": "PRIVATE", "name": "Particular" }, …]` — solo los permitidos | `display_order` | V5 |
| `GET /api/catalog/plans` | — | `[{ "code": "RC", "name": "RC — Responsabilidad civil", "description": "Daños a terceros", "monthlyRate": 0.0010 }, …]` | RC, THIRD_PARTY_FULL, ALL_RISK | P1, P2 |

Los planes **no** se filtran por tipo de vehículo (regla P2 del manual): `GET /api/catalog/plans` ignora cualquier parámetro y devuelve siempre los tres planes.

Parámetros de los catálogos:

- `vehicleType` tiene que ser exactamente uno de los códigos de V1 (`AUTO`, `MOTO`, `CAMIONETA`, `CAMION`; distingue mayúsculas). Otro valor → `400 VALIDATION_ERROR` con el campo en `INVALID_VALUE`.
- Un parámetro ausente o vacío → `400 VALIDATION_ERROR` con el campo en `REQUIRED`. Un número mal formado (`year=abc`, `brandId=x`) → `INVALID_VALUE` (03 §8).
- Un `year` fuera de `2010…año actual`, o un `brandId` o `modelId` inexistente, no es un error: no hay modelos disponibles y la respuesta es `[]`. El `INVALID_VALUE` por año fuera de rango de §2.2 se aplica al `QuoteInput` (§6.1).

### `GET /api/valuations?versionId={id}&year={año}`

Suma asegurada sugerida y rango (reglas S1 a S4).

**200 OK**

```json
{
  "versionId": 5,
  "year": 2018,
  "vehicleAge": 8,
  "value0km": 18000000.00,
  "suggestedAmount": 10800000.00,
  "minAmount": 8640000.00,
  "maxAmount": 12960000.00
}
```

**Errores:** `422 VEHICLE_NOT_AVAILABLE` si la versión no existe o su modelo no está disponible ese año (incluye un `year` fuera de `2010…año actual`). `422 NO_VALUATION` si la versión no tiene valuación (S6); se verifica después de la disponibilidad. Parámetro ausente, vacío o mal formado → `400 VALIDATION_ERROR` como en los catálogos.

---

## 6. Cotizaciones

### 6.1. `QuoteInput` (request de Cotizar y de Guardar)

Los dos endpoints reciben **exactamente** el mismo cuerpo. Nunca se envían precios ni factores (decisión D9).

```json
{
  "documentType": "DNI",
  "documentNumber": "30123456",
  "vehicleType": "AUTO",
  "year": 2018,
  "versionId": 5,
  "usageType": "PRIVATE",
  "plate": "abc123",
  "planCode": "THIRD_PARTY_FULL",
  "insuredAmount": 10800000
}
```

| Campo | Validación (400 `VALIDATION_ERROR`) |
| --- | --- |
| `documentType` | Obligatorio; `DNI` o `CUIT` |
| `documentNumber` | Obligatorio; formato C3/C4 → `INVALID_DOCUMENT` como error de campo (`fields`), junto con los demás errores de campo. A diferencia de `GET /api/customers`, acá no es un error de primer nivel |
| `vehicleType` | Obligatorio; valor de `vehicle_type` |
| `year` | Obligatorio; entre 2010 y el año actual → si no, `INVALID_VALUE` |
| `versionId` | Obligatorio |
| `usageType` | Obligatorio; código existente |
| `plate` | Obligatorio; `^[A-Za-z]{3}[0-9]{3}$` → `INVALID_PLATE`. Se normaliza a mayúsculas |
| `planCode` | Obligatorio; código existente |
| `insuredAmount` | Obligatorio; `> 0`; hasta 2 decimales |

Todos los errores de campo se informan juntos en un solo `VALIDATION_ERROR` (incluidos el año fuera de rango y los códigos inexistentes). Dos excepciones: si `documentType` es inválido, `documentNumber` no se evalúa (no se sabe si es DNI o CUIT); y si el JSON no se puede leer (por ejemplo `"year": "abc"`), se informa solo el campo que lo impidió (03 §8). Si pasan las validaciones de formato, se aplican las reglas de negocio **en este orden**, y se devuelve el primer error:

1. Cliente existente → `404 CUSTOMER_NOT_FOUND`
2. Persona física de 18 años o más → `422 CUSTOMER_UNDERAGE`
3. Versión existente, del `vehicleType` indicado y disponible para `year` → `422 VEHICLE_NOT_AVAILABLE`
4. Uso permitido para el tipo → `422 USAGE_NOT_ALLOWED`
5. Versión con valuación → `422 NO_VALUATION`
6. Suma asegurada dentro de [mín, máx] → `422 INSURED_AMOUNT_OUT_OF_RANGE`

### 6.2. `QuoteCalculation` (respuesta de Cotizar)

```json
{
  "customer": { "…": "CustomerResponse (§4)" },
  "vehicle": {
    "vehicleType": "AUTO",
    "year": 2018,
    "vehicleAge": 8,
    "brand": { "id": 2, "name": "Volkswagen" },
    "model": { "id": 3, "name": "Gol" },
    "version": { "id": 5, "name": "Base" },
    "usageType": { "code": "PRIVATE", "name": "Particular" },
    "plate": "ABC123"
  },
  "plan": { "code": "THIRD_PARTY_FULL", "name": "Terceros completo", "description": "RC + robo e incendio totales y parciales + destrucción total + granizo + cristales" },
  "valuation": {
    "value0km": 18000000.00,
    "suggestedAmount": 10800000.00,
    "minAmount": 8640000.00,
    "maxAmount": 12960000.00
  },
  "insuredAmount": 10800000.00,
  "factors": {
    "planRate": 0.0025,
    "zoneCode": "ZONA_1",
    "zoneFactor": 1.2000,
    "usageFactor": 1.0000,
    "vehicleAgeFactor": 1.1000,
    "driverAge": 22,
    "driverAgeFactor": 1.3000
  },
  "breakdown": [
    { "step": "PLAN_BASE",   "operand": 0.0025, "amount": 27000.00 },
    { "step": "ZONE",        "operand": 1.2000, "amount": 32400.00 },
    { "step": "USAGE",       "operand": 1.0000, "amount": 32400.00 },
    { "step": "VEHICLE_AGE", "operand": 1.1000, "amount": 35640.00 },
    { "step": "DRIVER_AGE",  "operand": 1.3000, "amount": 46332.00 }
  ],
  "monthlyPremium": 46332.00,
  "taxRate": 0.2100,
  "taxAmount": 9729.72,
  "totalAmount": 56061.72
}
```

- `breakdown` sigue siempre ese orden. `amount` es el resultado acumulado de cada paso, redondeado a 2 decimales **solo para mostrar** (ver README, decisión P3). El valor válido es `monthlyPremium`.
- Para empresas: `factors.driverAge` es `null` y `driverAgeFactor` es `1.0000`.

### 6.3. `POST /api/quotes/calculate` — Cotizar

Calcula sin guardar nada (manual 5.2): no crea filas ni consume números.

- **Request:** `QuoteInput`
- **200 OK:** `QuoteCalculation`
- **Errores:** los de §6.1

### 6.4. `POST /api/quotes` — Guardar cotización

Vuelve a validar y calcular con las tarifas vigentes y guarda el resultado (Q1, Q2).

- **Request:** `QuoteInput`
- **201 Created** con `Location: /api/quotes/COT-2026-000001` y cuerpo `QuoteDetail`
- **Errores:** los de §6.1

### 6.5. `QuoteDetail`

Es `QuoteCalculation` más estos campos:

```json
{
  "number": "COT-2026-000001",
  "status": "CALCULATED",
  "createdAt": "2026-11-20T10:00:00-03:00",
  "quoteDate": "2026-11-20",
  "expiresAt": "2026-12-05",
  "policyNumber": null,
  "…": "todos los campos de QuoteCalculation"
}
```

En `QuoteDetail`, todos los valores (`valuation`, `factors`, `breakdown`, importes) salen del **snapshot** guardado, no de las tarifas actuales (Q2). `customer` y `vehicle` se arman con los datos precargados, que no cambian; `customer.age` se calcula a la fecha de hoy, como en §4 (la edad usada en el cálculo es `factors.driverAge`, del snapshot). `policyNumber` tiene un valor solo si `status = EMITTED`.

### 6.6. `GET /api/quotes` — Mis cotizaciones

Devuelve las cotizaciones del productor del token (Q5), de la más reciente a la más antigua (`createdAt` desc; si dos tienen el mismo `createdAt`, primero la guardada última, `id` desc). No tiene paginación. Antes de responder, pasa a `EXPIRED` las vencidas (decisión D12).

**200 OK**

```json
[
  {
    "number": "COT-2026-000001",
    "createdAt": "2026-11-20T10:00:00-03:00",
    "status": "CALCULATED",
    "customerName": "Lucía Fernández",
    "vehicleType": "AUTO",
    "brandName": "Volkswagen",
    "modelName": "Gol",
    "planName": "Terceros completo",
    "totalAmount": 56061.72
  }
]
```

`customerName` es "nombre apellido" para personas físicas y la razón social para empresas.

### 6.7. `GET /api/quotes/{number}` — Detalle de cotización

- **200 OK:** `QuoteDetail`. Si está vencida, primero la pasa a `EXPIRED` (D12).
- **404 QUOTE_NOT_FOUND:** si no existe **o** es de otro productor (Q5). No se distingue un caso del otro.
- Cualquier `{number}` que no corresponda a una cotización propia, `calculate` incluido (`GET /api/quotes/calculate`), da `404 QUOTE_NOT_FOUND`.

---

## 7. Pólizas

### 7.1. `POST /api/quotes/{number}/policy` — Emitir póliza

**Request**

```json
{ "startDate": "2026-11-20" }
```

**201 Created** con `Location: /api/policies/POL-2026-000001` y cuerpo `PolicyDetail`.

Validaciones, en este orden:

| # | Caso | Respuesta | Regla |
| --- | --- | --- | --- |
| 1 | Falta `startDate` | `400 VALIDATION_ERROR` (`REQUIRED`) | — |
| 2 | Cotización inexistente o de otro productor | `404 QUOTE_NOT_FOUND` | Q5, E10 |
| 3 | Cotización `EMITTED` | `409 QUOTE_ALREADY_EMITTED` | E2 |
| 4 | Cotización `EXPIRED` o `CALCULATED` con `expiresAt < hoy` (en este caso queda guardada como `EXPIRED`) | `422 QUOTE_EXPIRED` | E1, E3 |
| 5 | `startDate < hoy` o `startDate > hoy + 30 días` | `422 INVALID_START_DATE` | E4 |

### 7.2. `PolicyDetail`

```json
{
  "number": "POL-2026-000001",
  "status": "ACTIVE",
  "startDate": "2026-11-20",
  "endDate": "2027-11-20",
  "issuedAt": "2026-11-20T11:00:00-03:00",
  "quoteNumber": "COT-2026-000001",
  "customer": { "…": "CustomerResponse (§4)" },
  "vehicle": { "…": "igual que en QuoteCalculation" },
  "plan": { "code": "THIRD_PARTY_FULL", "name": "Terceros completo", "description": "…" },
  "insuredAmount": 10800000.00,
  "monthlyPremium": 46332.00,
  "taxRate": 0.2100,
  "taxAmount": 9729.72,
  "totalAmount": 56061.72
}
```

Los importes y condiciones salen de la cotización de origen (E6). `customer.age` se calcula a la fecha de hoy, como en §4 y §6.5.

### 7.3. `GET /api/policies/{number}` — Detalle de póliza

- **200 OK:** `PolicyDetail`. Si `endDate < hoy` y está `ACTIVE`, primero la pasa a `EXPIRED` (8.2, D12).
- **404 POLICY_NOT_FOUND:** si no existe o su cotización es de otro productor (E10).

No hay listado de pólizas: el manual no lo pide. Se llega a una póliza desde el detalle de su cotización.

---

## 8. Resumen de endpoints

| Método | Ruta | Auth | Respuesta OK |
| --- | --- | --- | --- |
| POST | `/api/auth/login` | No | 200 `LoginResponse` |
| GET | `/api/auth/me` | Sí | 200 `Producer` |
| GET | `/api/customers` | Sí | 200 `CustomerResponse` |
| GET | `/api/catalog/vehicle-types` | Sí | 200 array |
| GET | `/api/catalog/years` | Sí | 200 array |
| GET | `/api/catalog/brands` | Sí | 200 array |
| GET | `/api/catalog/models` | Sí | 200 array |
| GET | `/api/catalog/versions` | Sí | 200 array |
| GET | `/api/catalog/usage-types` | Sí | 200 array |
| GET | `/api/catalog/plans` | Sí | 200 array |
| GET | `/api/valuations` | Sí | 200 `Valuation` |
| POST | `/api/quotes/calculate` | Sí | 200 `QuoteCalculation` |
| POST | `/api/quotes` | Sí | 201 `QuoteDetail` |
| GET | `/api/quotes` | Sí | 200 array de `QuoteListItem` |
| GET | `/api/quotes/{number}` | Sí | 200 `QuoteDetail` |
| POST | `/api/quotes/{number}/policy` | Sí | 201 `PolicyDetail` |
| GET | `/api/policies/{number}` | Sí | 200 `PolicyDetail` |
