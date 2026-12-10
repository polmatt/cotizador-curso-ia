---
name: diferidos-y-conocidos
description: Cosas aprobadas como diferidas (etapas 0 y 1) que hay que verificar en etapas posteriores, y desvíos de la SPEC ya conocidos que no se reportan
metadata:
  type: project
---

**Diferidos aprobados (verificar que se hagan en su etapa):**
- Etapa 1 (verificado en la revisión de etapa 1): SecurityConfig, JwtService, AuthenticationEntryPoint con ApiError y la entidad `Producer`. El resto de las entidades JPA se crean en la etapa de su paquete (customer → 2, catalog/tariff → 3–4, quote → 5, policy → 6).
- Etapa 5: CA-AUTH-04 (a)(b)(c) también tiene que probarse sobre `GET /api/quotes` (cambio de 06 aprobado en etapa 1). Verificar que se agregue el test.
- Etapa 7: `authInterceptor` y `errorInterceptor` en `provideHttpClient(withInterceptors([...]))` (en etapa 0 quedó `withInterceptors([])`). También la config del snackbar (5 s, acción "Cerrar", 04 §2), que no se configuró globalmente. 04 no dice dónde se usa `GET /api/auth/me` (02 §3 dice "validar la sesión al recargar"): si el frontend lo usa o no, preguntar.
- Aprobado (no es desvío): `fields[].code` = REQUIRED para @NotNull/@NotBlank/@NotEmpty, INVALID_VALUE para el resto; `-Duser.timezone` en surefire y spring-boot:run; Testcontainers con @DynamicPropertySource; `MatDatepickerIntl` en `shared/forms/datepicker-intl.ts`.
- Aprobado en etapa 1 (no es desvío): `iat` truncado a segundos; el login ignora el header `Authorization`; hash de relleno BCrypt aleatorio; `JwtProperties` falla si el secreto < 32 bytes; formLogin/httpBasic/logout/requestCache deshabilitados; `/api/auth/me` lee el productor de la base y da 401 UNAUTHENTICATED si no existe.

**Conocidos en la SPEC (no reportar como desvío del código):**
- 05 §6 dice "19 filas" en `usage_type_vehicle_types`, la matriz da 17; el código carga 17.
- Códigos postales de clientes 901–903 (C1043, B1754, B7600) no están en 05 §9.1.

**Why:** el usuario los aprobó en los planes de las etapas 0 y 1 (2026-12-10).
**How to apply:** en la revisión de cada etapa, chequear que lo diferido para esa etapa se haya hecho; no volver a reportar lo conocido salvo que la SPEC ya se haya corregido y el código no.
