---
name: diferidos-y-conocidos
description: Cosas aprobadas como diferidas (etapas 0 a 3) que hay que verificar en etapas posteriores, y desvíos de la SPEC ya conocidos
metadata:
  type: project
---

**Diferidos aprobados (verificar que se hagan en su etapa):**
- Entidades JPA en la etapa de su paquete: customer (hecho en 2), catalog (hecho en 3, con `VehicleType` enum y `UsageType.isAllowedFor` listo para V5), tariff → 4, quote → 5, policy → 6.
- Etapa 4 (README §6, cambios de etapas 2 y 3): CA-CLI-10 (b), 11, 12; CA-VEH-03, 08 (b), 09, 11, 12 (a), 13, 14; CA-SUM-06, 07, 08 (b); CA-PLAN-02, 03.
- Etapa 5 (README §6): CA-CLI-10 (c) (además: no crea fila en `quotes`), CA-VEH-12 (b) y CA-AUTH-04 (a)(b)(c) sobre `GET /api/quotes`.
- Etapa 7: `authInterceptor` y `errorInterceptor` en `provideHttpClient(withInterceptors([...]))` (en etapa 0 quedó `withInterceptors([])`). También la config del snackbar (5 s, acción "Cerrar", 04 §2). 04 no dice dónde se usa `GET /api/auth/me` (02 §3 dice "validar la sesión al recargar"): si el frontend lo usa o no, preguntar.
- Aprobado (no es desvío): `fields[].code` = REQUIRED para @NotNull/@NotBlank/@NotEmpty, INVALID_VALUE para el resto; `-Duser.timezone` en surefire y spring-boot:run; Testcontainers con @DynamicPropertySource; `MatDatepickerIntl` en `shared/forms/datepicker-intl.ts`.
- Aprobado en etapa 1 (no es desvío): `iat` truncado a segundos; el login ignora el header `Authorization`; hash de relleno BCrypt aleatorio; `JwtProperties` falla si el secreto < 32 bytes; formLogin/httpBasic/logout/requestCache deshabilitados; `/api/auth/me` lee el productor de la base y da 401 UNAUTHENTICATED si no existe.
- Aprobado en etapa 2 (no es desvío): códigos técnicos `NOT_FOUND` 404 y `UNSUPPORTED_MEDIA_TYPE` 415; `documentType` exacto `DNI`|`CUIT` (otro, incluido `dni` → 400 VALIDATION_ERROR/INVALID_VALUE); parámetro ausente o vacío → REQUIRED; DNI con guiones → INVALID_DOCUMENT; `GlobalExceptionHandler` deja un solo error por campo (REQUIRED gana) y saca duplicados en todas las VALIDATION_ERROR; `CustomerService.getByDocument(...)` es la búsqueda reutilizable para cotizar.
- Aprobado en etapa 3 (no es desvío): año fuera de rango en marcas/modelos → `[]`, en valuaciones → 422 VEHICLE_NOT_AVAILABLE; `vehicleType` exacto en mayúsculas (otro → INVALID_VALUE); `brandId`/`modelId` inexistente → `[]`; `/api/catalog/plans` ignora parámetros; nombres de tipos de vehículo de CA-VEH-01; con `year=abc` + otro faltante solo se informa `year`; orden alfabético por collation de PostgreSQL.

**Conocidos en la SPEC:** ninguno pendiente (los de etapa 0, "19 filas" en 05 §6 y códigos postales 901–903, ya se corrigieron en la SPEC al 2026-12-10).

**Why:** el usuario los aprobó en los planes de las etapas 0 a 3 (2026-12-10).
**How to apply:** en la revisión de cada etapa, chequear que lo diferido para esa etapa se haya hecho; no volver a reportar lo conocido salvo que la SPEC ya se haya corregido y el código no.
