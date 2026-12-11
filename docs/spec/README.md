# SPEC — Cotizador de seguros de vehículos

| | |
| --- | --- |
| Versión | 0.2 (borrador) — 09/12/2026 (frontend: Angular 22 + Angular Material) |
| Fuentes | [`relevamiento.md`](../../relevamiento.md) · [`docs/manual-funcional.md`](../manual-funcional.md) v1.0 |
| Lectores | Equipo de desarrollo e IA |

> Esta SPEC describe **cómo se construye** el sistema. No agrega reglas de negocio: traduce a decisiones técnicas las que están en el manual funcional. Si algo de esta SPEC contradice al manual, gana el manual y hay que corregir la SPEC.

---

## 1. Cómo se usa (Spec-Driven Development)

1. La SPEC es la **fuente de verdad**. El código se genera a partir de ella y se verifica contra ella.
2. Si cambia el comportamiento del sistema, **primero** se actualiza el manual o esta SPEC y **después** el código.
3. Cada criterio de aceptación de [`06-criterios-de-aceptacion.md`](06-criterios-de-aceptacion.md) se convierte en un test automático. Una etapa está terminada cuando pasan **todos** sus criterios.
4. Cuando le pidas algo a la IA, indicale qué archivos de la SPEC tiene que leer. Si encuentra un hueco, tiene que preguntar y no suponer.

---

## 2. Índice

| Archivo | Responsabilidad | Lo lee |
| --- | --- | --- |
| [`README.md`](README.md) | Índice, stack, convenciones transversales, decisiones y trazabilidad | Todos |
| [`01-modelo-de-datos.md`](01-modelo-de-datos.md) | Tablas, columnas, tipos, restricciones y migraciones | Backend |
| [`02-api.md`](02-api.md) | **Contrato único** de la API REST: endpoints, JSON y errores | Backend y frontend |
| [`03-backend.md`](03-backend.md) | Arquitectura Spring Boot, algoritmos de cálculo y validación, transacciones y seguridad | Backend |
| [`04-frontend.md`](04-frontend.md) | Arquitectura Angular, rutas, pantallas, comportamiento de formularios y formatos | Frontend |
| [`05-datos-iniciales.md`](05-datos-iniciales.md) | Datos precargados de demo y datos extra solo para tests | Backend y QA |
| [`06-criterios-de-aceptacion.md`](06-criterios-de-aceptacion.md) | Casos verificables con datos y fechas fijas, por regla del manual | Todos |

---

## 3. Stack

| Capa | Tecnología | Versión |
| --- | --- | --- |
| Backend | Java | 21 (LTS) |
| | Spring Boot (Web, Data JPA, Validation, Security, OAuth2 Resource Server) | 3.5.x |
| | Build | Maven |
| | Migraciones | Flyway |
| Base de datos | PostgreSQL | 16 |
| Frontend | Angular (standalone components, signals, reactive forms, sin `zone.js`) | 22.x |
| | Angular Material + CDK (Material 3) + Material Symbols | 22.x |
| | `@angular/material-date-fns-adapter` + `date-fns` (fechas del datepicker) | 22.x / 4.x |
| | Node.js (requisito de Angular 22: `^22.22.3`, `^24.15.0` o `>=26`) | 24 LTS |
| Autenticación | JWT Bearer firmado con HS256 | — |
| Tests backend | JUnit 5, AssertJ, MockMvc, Testcontainers (PostgreSQL 16) | — |
| Tests frontend | Tests de componentes de Angular con Vitest (el runner por defecto de Angular 22) y harnesses de Angular Material | — |
| Entorno local | `docker-compose.yml` con PostgreSQL | — |

**Estructura del repositorio**

```
cotizador-seguros/
├── relevamiento.md
├── docs/
│   ├── manual-funcional.md
│   └── spec/            ← esta carpeta
├── backend/             ← proyecto Maven (Spring Boot)
├── frontend/            ← proyecto Angular CLI
└── docker-compose.yml   ← PostgreSQL 16 para desarrollo
```

---

## 4. Convenciones transversales

Estas reglas valen para todos los archivos de la SPEC y para todo el código.

| Tema | Convención |
| --- | --- |
| Idioma técnico | Inglés para tablas, columnas, clases, endpoints, campos JSON y códigos de error. |
| Idioma de la interfaz | Español rioplatense. Los textos al usuario son **exactamente** los de la sección 9 del manual. |
| Códigos de dominio | Se mantienen los del relevamiento: tipos de vehículo `AUTO`, `MOTO`, `CAMIONETA`, `CAMION`; zonas `ZONA_1`…`ZONA_7`; estados `CALCULATED`, `EMITTED`, `EXPIRED`, `ACTIVE`. Los que el relevamiento no define van en inglés: planes `RC`, `THIRD_PARTY_FULL`, `ALL_RISK`; usos `PRIVATE`, `COMMERCIAL`, `TAXI`, `CARGO`, `PASSENGER`, `AGRICULTURAL`, `DELIVERY`. |
| Zona horaria | `America/Argentina/Buenos_Aires`. "Hoy", la edad, la antigüedad, el vencimiento y el año del número se calculan con la fecha **en esa zona**. |
| Reloj | El backend nunca usa `LocalDate.now()` sin argumentos: toma la fecha y la hora de un `java.time.Clock` inyectado. En los tests el reloj es fijo y se puede mover. |
| "Hoy" en los criterios | **20/11/2026**, salvo que el criterio indique otra fecha. |
| Importes | `NUMERIC(15,2)` en la base y `BigDecimal` en Java. En el JSON van como número (`56061.72`). |
| Tasas y factores | `NUMERIC(7,4)` en la base y `BigDecimal` en Java (`0.0025`, `1.2000`). |
| Redondeo | `RoundingMode.HALF_UP` a 2 decimales **solo al final** de cada resultado (prima e impuestos). Valuaciones: `HALF_UP` a miles de pesos. |
| Fechas en el JSON | ISO-8601: fecha `2026-11-20`; fecha y hora con offset `2026-11-20T10:00:00-03:00`. |
| Fechas en pantalla | `dd/MM/yyyy`. Importes con formato `$ 56.061,72` (locale `es-AR`). |
| Identificadores públicos | Las URLs de cotizaciones y pólizas usan el número de negocio (`COT-2026-000001`, `POL-2026-000001`). Los ids numéricos internos no salen de la base, salvo en los catálogos. |
| Fuente del cálculo | El precio lo calcula **siempre** el backend. El frontend solo lo muestra (manual 7.1). |

---

## 5. Decisiones técnicas

### 5.1. Decididas en la sesión de especificación (01/12/2026)

| # | Tema | Decisión | Regla del manual |
| --- | --- | --- | --- |
| D1 | Versiones | Java 21 + Spring Boot 3.5 + Angular 22 + PostgreSQL 16 (Angular 19 → 22 el 09/12/2026) | — |
| D2 | Autenticación | JWT Bearer, sin estado en el servidor | 5.1 |
| D3 | Migraciones y datos iniciales | Flyway (scripts SQL versionados) | 4 |
| D4 | Idioma técnico | Inglés; textos al usuario en español | 9 |
| D5 | Snapshot del cálculo | Columnas explícitas en `quotes` (no JSONB) | Q2 |
| D6 | Identificador en la API | Número de negocio en la URL | Q7, E9 |
| D7 | Correlativo | Tabla `number_sequences` con `SELECT … FOR UPDATE` | Q7, E9 |
| D8 | Importes | `NUMERIC` + `BigDecimal` + `HALF_UP` | 7.1 |
| D9 | Guardar cotización | El frontend manda los mismos datos de entrada que en Cotizar; el backend **vuelve a validar y calcular**. Nunca recibe precios. | Q1, 7.1 |
| D10 | Vencimiento inclusivo | La cotización está vigente mientras `hoy <= expires_at`; pasa a `EXPIRED` desde el día siguiente. Lo mismo para la póliza con `end_date`. | Q3, 8.1, 8.2 |
| D11 | Formato de error | `{ code, message, fields }` | 9 |
| D12 | Vencimiento al consultar | Listar y ver el detalle **persisten** el paso a `EXPIRED` | 8.1, 8.2 |
| D13 | Componentes de UI | Angular Material (licencia MIT). Reemplaza a PrimeNG el 09/12/2026: PrimeNG 22, la única versión compatible con Angular 22, tiene licencia comercial y exige una clave. | — |
| D14 | Fecha fija de los criterios | 20/11/2026 | — |
| D15 | Casos borde sin datos de demo | Seed aparte, solo para tests (menor de edad, cumple 18 ese día, ZONA_6, versión sin valuación) | C5, C7, S6 |
| D16 | Nivel de automatización | JUnit (unitario) + MockMvc/Testcontainers (API) + tests de componentes Angular. Sin E2E. | — |

### 5.2. Decisiones por defecto (a validar)

El manual no las resuelve explícitamente. Se tomaron porque son la interpretación más directa y están cubiertas por criterios. **Revisalas**: si alguna no corresponde, se corrige acá y en el criterio indicado.

| # | Hueco | Decisión por defecto | Criterio |
| --- | --- | --- | --- |
| P1 | ¿Mínimo y máximo se calculan sobre el sugerido redondeado o sin redondear? | Sobre el **sugerido ya redondeado** a miles, y después se redondean a miles. | CA-SUM-04 |
| P2 | ¿Los impuestos se calculan sobre la prima redondeada? | Sí: impuestos = prima mensual (ya redondeada) × 21 %, y se redondean. Es lo que muestra el ejemplo 1 del manual. | CA-CALC-01 |
| P3 | Los pasos intermedios del desglose | Se muestran redondeados a 2 decimales **solo para informar**. El cálculo usa los valores sin redondear, así que el último paso puede no coincidir con multiplicar el paso anterior mostrado. | CA-CALC-05 |
| P4 | Póliza que empieza un 29/02 | Termina el 28/02 del año siguiente (comportamiento de `LocalDate.plusYears(1)`). | CA-EMI-11 |
| P5 | DNI con puntos (`30.123.456`) | No se acepta: solo dígitos (C3 dice "dígitos numéricos"). | CA-CLI-06 |
| P6 | Patente en minúsculas | Se acepta y se convierte a mayúsculas (V6: "se guarda en mayúsculas"). | CA-VEH-12 |
| P7 | Dígito verificador del CUIT | Algoritmo módulo 11 con pesos 5-4-3-2-7-6-5-4-3-2. Si el resultado es 11, el dígito es 0; si es 10, el CUIT es inválido. | CA-CLI-04, CA-CLI-14 |
| P8 | Alcance del correlativo | Uno por tipo (`COT`/`POL`) y por año, **compartido entre productores**. | CA-COT-06 |
| P9 | Búsqueda de un cliente menor de edad | La búsqueda lo devuelve (200, con su edad). El frontend muestra el mensaje y bloquea; el backend lo rechaza al cotizar y al guardar. | CA-CLI-10, CA-UI-04 |
| P10 | Decimales de la suma asegurada | Se aceptan hasta 2 decimales, sin contar los ceros a la derecha: `10800000.100` se acepta y se toma como `10800000.10`; `10800000.001` es `INVALID_VALUE`. | — |
| P11 | Errores que la interfaz no permite provocar | Tienen código y mensaje técnico (no figuran en el manual): `VEHICLE_NOT_AVAILABLE`, `USAGE_NOT_ALLOWED`, `INVALID_VALUE`, `UNAUTHENTICATED`. | CA-VEH-08, CA-VEH-11 |
| P12 | Cascada del bloque Vehículo | El año no depende del tipo: cambiar el tipo **no** vacía el año. La patente no depende de nada. | CA-UI-05 |
| P13 | Duración de la sesión | El token dura 8 horas. Si vence, se vuelve al login. | CA-AUTH-04 |
| P14 | Orden de los catálogos | Marcas y modelos en orden alfabético; versiones `Base` y después `Full`; planes y usos en el orden del manual. | CA-VEH-04 |
| P15 | Tarifas versionables | La tasa de impuestos (21 %) y el factor de empresa (1,00) también son tarifas y se guardan en el snapshot de la cotización (Q2). | CA-COT-03 |
| P16 | ¿Cuándo se busca el cliente? | Con el botón **Buscar** o con Enter en el número. Si el formato es inválido, no se llama a la API. | CA-UI-15 |

---

## 6. Etapas de desarrollo

Cada etapa se implementa completa (código, tests y verificación) antes de pasar a la siguiente. Está terminada cuando cumple la **definición de terminado** de [06-criterios-de-aceptacion.md](06-criterios-de-aceptacion.md) §12 para sus criterios.

| Etapa | Alcance | Criterios | Leer |
| --- | --- | --- | --- |
| 0 | Esqueleto: proyecto Maven, `docker-compose.yml`, migraciones V1–V4, datos de test, `ClockConfig`, manejo de errores; proyecto Angular con configuración (§2 de 04-frontend), proxy y tema | Ninguno: `mvn verify` y `ng build` pasan, y Flyway aplica las migraciones | 01, 03 §1–3 y §8, 04 §1–2, 05 |
| 1 | Autenticación | CA-AUTH-* | 02 §3, 03 §6 |
| 2 | Clientes | CA-CLI-01 a 09, CA-CLI-10 (a), CA-CLI-13, CA-CLI-14 | 02 §4, 03 §4.1–4.2 |
| 3 | Catálogo, valuación y planes | CA-VEH-01, 02, 04 a 07, 08 (a), 10 · CA-SUM-01 a 05, 08 (a), 09 · CA-PLAN-01 | 02 §5, 03 §4.3 y §5.1 |
| 4 | Cálculo del precio | CA-CALC-01 a 10 · CA-CLI-10 (b), 11, 12 · CA-VEH-03, 08 (b), 09, 11, 12 (a), 13, 14 · CA-SUM-06, 07, 08 (b) · CA-PLAN-02, 03 | 02 §6.1–6.2, 03 §5.2–5.3 |
| 5 | Cotizaciones (guardar, listar, ver, vencer) | CA-COT-01 a 11 · CA-CALC-11 · CA-CLI-10 (c) · CA-VEH-12 (b) · CA-AUTH-04 sobre `GET /api/quotes` | 02 §6, 03 §7.1–7.3 |
| 6 | Pólizas (emitir, ver) | CA-EMI-*, CA-POL-* · CA-COT-12, 13 | 02 §7, 03 §7.4 |
| 7 | Frontend completo | CA-UI-* | 04 completo |

---

## 7. Trazabilidad: regla → criterios

| Regla del manual | Dónde se implementa | Criterios |
| --- | --- | --- |
| 5.1 Ingreso | 02-api §3 · 03-backend §6 · 04-frontend §4.1 | CA-AUTH-01 a 04, CA-UI-01 |
| C1 Cliente existente | 02-api §4 | CA-CLI-01, 08, 09, CA-UI-02 |
| C2 DNI/CUIT → tipo | 01-modelo §3.4 | CA-CLI-01, 02 |
| C3 Formato DNI | 03-backend §4.1 | CA-CLI-06, 07, CA-UI-15 |
| C4 Formato y DV del CUIT | 03-backend §4.1 | CA-CLI-02 a 05, 14, CA-UI-15 |
| C5 Mayor de 18 | 03-backend §4.2 | CA-CLI-10 a 12, CA-UI-04 |
| C6 Cliente solo lectura | 04-frontend §4.2 | CA-UI-03 |
| C7 Localidad → zona | 01-modelo §3.3 | CA-CLI-13, CA-CALC-07 |
| V1 Tipos de vehículo | 02-api §5 | CA-VEH-01 |
| V2 Año de fabricación | 04-frontend §4.2 (etiqueta del campo) | Por diseño |
| V3 Rango de años | 03-backend §4.3 | CA-VEH-02, 03 |
| V4 Filtros en cascada | 02-api §5 · 04-frontend §4.2 | CA-VEH-04 a 09, CA-UI-05 |
| V5 Uso permitido | 01-modelo §3.6 | CA-VEH-10, 11 |
| V6 Patente | 03-backend §4.1 | CA-VEH-12 a 14, CA-UI-13 |
| V7 Un vehículo por cotización | 01-modelo §3.10 (columnas del vehículo en `quotes`) | Por diseño |
| S1–S4 Valuación | 03-backend §5.1 | CA-SUM-01 a 05, 09 |
| S5 Rango de la suma | 03-backend §5.1 | CA-SUM-06, 07, CA-UI-06 |
| S6 Sin valuación | 03-backend §5.1 | CA-SUM-08 |
| P1–P2 Plan | 02-api §5 | CA-PLAN-01 a 03 |
| P3 Sin adicionales | 01-modelo (no hay tablas) | Por diseño |
| 7 Cálculo del precio | 03-backend §5.2 | CA-CALC-01 a 11 |
| 5.2 Botones Cotizar / Guardar | 04-frontend §4.2 | CA-UI-07, 08, 14 |
| 5.3 Detalle de cotización | 02-api §6.7 · 04-frontend §4.3 | CA-COT-13, CA-UI-09, 11 |
| 5.5 Mis cotizaciones | 02-api §6.6 · 04-frontend §4.5 | CA-COT-06, CA-UI-12 |
| Q1 Guardar lo calculado | 03-backend §7.1 · 04-frontend §4.2 | CA-COT-02, CA-CALC-11, CA-UI-07 |
| Q2 Snapshot | 01-modelo §3.10 | CA-COT-03 |
| Q3 Vence a 15 días | 03-backend §7.3 | CA-COT-01, 09, 10 |
| Q4 No se modifica | 02-api (sin PUT/PATCH/DELETE) | CA-COT-04 |
| Q5, E10 Visibilidad | 03-backend §6.2 | CA-COT-05, 06, CA-EMI-09 |
| Q6 Productor creador | 01-modelo §3.10 | CA-COT-01 |
| Q7, E9 Numeración | 03-backend §7.2 | CA-COT-01, 06 a 08, CA-EMI-01, 10 |
| E1, E3 Solo Calculada y vigente | 03-backend §7.4 | CA-EMI-01, 07, 08, CA-UI-09 |
| E2 Una póliza por cotización | 03-backend §7.4 | CA-EMI-05, 06 |
| E4 Fecha de inicio | 03-backend §7.4 | CA-EMI-03, 04, CA-UI-10 |
| E5 Vigencia de 1 año | 03-backend §7.4 | CA-EMI-01, 03, 11 |
| E6 Condiciones de la cotización | 01-modelo §3.11 | CA-EMI-02 |
| E7, E8 Activa sin aprobación | 03-backend §7.4 | CA-EMI-01 |
| 8.1 Estados de cotización | 03-backend §7.3 | CA-COT-09 a 12 |
| 8.2 Estados de póliza | 03-backend §7.3 | CA-POL-01, 02 |
| 9 Mensajes | 02-api §2.3 · 04-frontend §3 | Todos los criterios de error · CA-UI-16 (título de la aplicación) |
