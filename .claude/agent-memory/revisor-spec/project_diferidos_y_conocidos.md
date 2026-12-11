---
name: diferidos-y-conocidos
description: Cosas aprobadas como diferidas (etapas 0 a 6) que hay que verificar en etapas posteriores, y desvíos de la SPEC ya conocidos
metadata:
  type: project
---

**Diferidos aprobados (verificar que se hagan en su etapa):**
- Entidades JPA en la etapa de su paquete: customer (2), catalog (3), tariff (4), quote (5), policy (6). Todas hechas.
- Etapa 4: hecha (CA-CALC-01 a 10 y los diferidos de 2 y 3), revisada el 2026-12-10.
- Etapa 5: revisada el 2026-12-10 (CA-COT-01 a 11, CA-CALC-11, CA-CLI-10 (c), CA-VEH-12 (b), CA-AUTH-04 sobre `GET /api/quotes`). Cambios de SPEC aprobados: 02 §6.6 desempate `id` desc; 02 §6.5 `customer.age` a hoy.
- Etapa 6: revisada el 2026-12-10 (CA-EMI-01 a 11, CA-POL-01/02, CA-COT-12/13). Los pendientes de etapa 5 se cumplieron (búsqueda de `policyNumber` con join a `q.producerId`; CA-COT-12 por API). Cambio de SPEC aprobado: 03 §8 `QuoteExpiredException extends BusinessException`, única subclase, para el `noRollbackFor` de §7.4.
- Aprobado en etapa 6 (no es desvío): `issued_at` truncado a segundos e `issue_date`/"hoy" del mismo instante; `customer.age` a hoy en PolicyDetail; `@RequestBody(required=false)` (sin cuerpo y `""` → REQUIRED); FOR UPDATE sin fetch joins; EXPIRED/EMITTED de la cotización por dirty checking (`markExpired`/`markEmitted`, columnas de `quotes` `updatable=false` salvo `status`); `get` de póliza: find por producer + UPDATE por id + relectura; EMITTED sin póliza → 500; `QuoteExpiredException` package-private en `policy/`; ciclo `quote` ↔ `policy` (QuoteMapper public).
- Etapa 7: revisada el 2026-12-11 (CA-UI-01 a 15, 104 tests verdes, `ng build` con warning de presupuesto). Diferidos de etapa 0 cumplidos: interceptores en `provideHttpClient` y snackbar 5 s "Cerrar". Cambios de SPEC aprobados: 04 §6 textos fijos en `labels.ts`; 04 §5 suma asegurada sin decimales si es entera.
- Aprobado en etapa 7 (no es desvío): `/api/auth/me` no se usa; `createdAt` en `-0300` y fechas sin hora sin conversión; controles con nombres de `QuoteInput` (+ `brandId`/`modelId` auxiliares); rango sin decimales como `MoneyFormatter`; `errorInterceptor` lanza `ApiError` plano y todo 5xx/red/cuerpo sin formato → `INTERNAL_ERROR`; alert borrado al cambiar un campo; `fields[i]` sin control → alert; cascada con `reset` sin eventos; sin cliente, bloques 2/3 deshabilitados conservando valores; tipo de documento vacío al inicio; diálogo con `'reload'` también por Esc/fondo tras QUOTE_EXPIRED/ALREADY_EMITTED; rango del datepicker lo valida el backend; pipe `rate` 0 o 2 decimales; `uiProviders` exportado para tests.
- Sigue abierto al cierre de etapa 6: `HttpMediaTypeNotAcceptableException` (`Accept: application/xml`) cae en el 500 (no está en 03 §8).
- Aprobado en etapa 5 (no es desvío): `created_at` como `Instant` con `ClockConfig.ZONE` al serializar; `@JdbcTypeCode(CHAR)` en `plate`; `QuoteMapper`; `@ManyToOne` LAZY y `producer_id` columna simple; `@JsonUnwrapped` de `QuoteCalculationResponse` en `QuoteDetailResponse`; `NumberSequenceService.next` con `Propagation.MANDATORY`.
- Aprobado en etapa 4 (no es desvío): `documentNumber` inválido en `QuoteInput` → error de campo INVALID_DOCUMENT dentro de VALIDATION_ERROR (02 §6.1); todos los errores de formato juntos antes de las reglas de negocio; `AgeFactorTable` pura con CA-CALC-09/10 como UNIT con fixture de 05 §7; empresas con `driverAge` null y `COMPANY_DRIVER_FACTOR`; tarifa faltante → 500 INTERNAL_ERROR con log.
- Aprobado (no es desvío): `fields[].code` = REQUIRED para @NotNull/@NotBlank/@NotEmpty, INVALID_VALUE para el resto; `-Duser.timezone` en surefire y spring-boot:run; Testcontainers con @DynamicPropertySource; `MatDatepickerIntl` en `shared/forms/datepicker-intl.ts`.
- Aprobado en etapa 1 (no es desvío): `iat` truncado a segundos; el login ignora el header `Authorization`; hash de relleno BCrypt aleatorio; `JwtProperties` falla si el secreto < 32 bytes; formLogin/httpBasic/logout/requestCache deshabilitados; `/api/auth/me` lee el productor de la base y da 401 UNAUTHENTICATED si no existe.
- Aprobado en etapa 2 (no es desvío): códigos técnicos `NOT_FOUND` 404 y `UNSUPPORTED_MEDIA_TYPE` 415; `documentType` exacto `DNI`|`CUIT` (otro, incluido `dni` → 400 VALIDATION_ERROR/INVALID_VALUE); parámetro ausente o vacío → REQUIRED; DNI con guiones → INVALID_DOCUMENT; `GlobalExceptionHandler` deja un solo error por campo (REQUIRED gana) y saca duplicados en todas las VALIDATION_ERROR; `CustomerService.getByDocument(...)` es la búsqueda reutilizable para cotizar.
- Aprobado en etapa 3 (no es desvío): año fuera de rango en marcas/modelos → `[]`, en valuaciones → 422 VEHICLE_NOT_AVAILABLE; `vehicleType` exacto en mayúsculas (otro → INVALID_VALUE); `brandId`/`modelId` inexistente → `[]`; `/api/catalog/plans` ignora parámetros; nombres de tipos de vehículo de CA-VEH-01; con `year=abc` + otro faltante solo se informa `year`; orden alfabético por collation de PostgreSQL.

**Conocidos en la SPEC:** ninguno pendiente (los de etapa 0, "19 filas" en 05 §6 y códigos postales 901–903, ya se corrigieron en la SPEC al 2026-12-10).

**Why:** el usuario los aprobó en los planes de las etapas 0 a 6 (2026-12-10).
**How to apply:** en la revisión de cada etapa, chequear que lo diferido para esa etapa se haya hecho; no volver a reportar lo conocido salvo que la SPEC ya se haya corregido y el código no.
