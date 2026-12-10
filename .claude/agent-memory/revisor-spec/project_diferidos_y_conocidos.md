---
name: diferidos-y-conocidos
description: Cosas aprobadas como diferidas (etapas 0 a 2) que hay que verificar en etapas posteriores, y desvíos de la SPEC ya conocidos que no se reportan
metadata:
  type: project
---

**Diferidos aprobados (verificar que se hagan en su etapa):**
- Entidades JPA en la etapa de su paquete: customer (hecho en 2: `Customer`, `Location`, enums `DocumentType`/`CustomerType`), catalog/tariff → 3–4, quote → 5, policy → 6.
- Etapa 4 (README §6, cambio de etapa 2): CA-CLI-10 (b), CA-CLI-11, CA-CLI-12.
- Etapa 5 (README §6): CA-CLI-10 (c) (además: no crea fila en `quotes`) y CA-AUTH-04 (a)(b)(c) sobre `GET /api/quotes`.
- Etapa 7: `authInterceptor` y `errorInterceptor` en `provideHttpClient(withInterceptors([...]))` (en etapa 0 quedó `withInterceptors([])`). También la config del snackbar (5 s, acción "Cerrar", 04 §2). 04 no dice dónde se usa `GET /api/auth/me` (02 §3 dice "validar la sesión al recargar"): si el frontend lo usa o no, preguntar.
- Aprobado (no es desvío): `fields[].code` = REQUIRED para @NotNull/@NotBlank/@NotEmpty, INVALID_VALUE para el resto; `-Duser.timezone` en surefire y spring-boot:run; Testcontainers con @DynamicPropertySource; `MatDatepickerIntl` en `shared/forms/datepicker-intl.ts`.
- Aprobado en etapa 1 (no es desvío): `iat` truncado a segundos; el login ignora el header `Authorization`; hash de relleno BCrypt aleatorio; `JwtProperties` falla si el secreto < 32 bytes; formLogin/httpBasic/logout/requestCache deshabilitados; `/api/auth/me` lee el productor de la base y da 401 UNAUTHENTICATED si no existe.
- Aprobado en etapa 2 (no es desvío): códigos técnicos `NOT_FOUND` 404 y `UNSUPPORTED_MEDIA_TYPE` 415; `documentType` exacto `DNI`|`CUIT` (otro, incluido `dni` → 400 VALIDATION_ERROR/INVALID_VALUE); parámetro ausente o vacío → REQUIRED; DNI con guiones → INVALID_DOCUMENT; `GlobalExceptionHandler` deja un solo error por campo (REQUIRED gana) y saca duplicados en todas las VALIDATION_ERROR; `CustomerService.getByDocument(...)` es la búsqueda reutilizable para cotizar.

**Conocidos en la SPEC (no reportar como desvío del código):**
- 05 §6 dice "19 filas" en `usage_type_vehicle_types`, la matriz da 17; el código carga 17.
- Códigos postales de clientes 901–903 (C1043, B1754, B7600) no están en 05 §9.1.

**Why:** el usuario los aprobó en los planes de las etapas 0 a 2 (2026-12-10).
**How to apply:** en la revisión de cada etapa, chequear que lo diferido para esa etapa se haya hecho; no volver a reportar lo conocido salvo que la SPEC ya se haya corregido y el código no.
