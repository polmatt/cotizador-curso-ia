---
name: diferidos-y-conocidos
description: Cosas aprobadas como diferidas en etapa 0 que hay que verificar en etapas posteriores, y desvíos de la SPEC ya conocidos que no se reportan
metadata:
  type: project
---

**Diferidos aprobados en etapa 0 (verificar que se hagan en su etapa):**
- Etapa 1: SecurityConfig, JwtService, AuthenticationEntryPoint (401 UNAUTHENTICATED con formato ApiError) y entidades JPA.
- Etapa 7: `authInterceptor` y `errorInterceptor` en `provideHttpClient(withInterceptors([...]))` (en etapa 0 quedó `withInterceptors([])`). También la config del snackbar (5 s, acción "Cerrar", 04 §2), que no se configuró globalmente.
- Aprobado (no es desvío): `fields[].code` = REQUIRED para @NotNull/@NotBlank/@NotEmpty, INVALID_VALUE para el resto; `-Duser.timezone` en surefire y spring-boot:run; Testcontainers con @DynamicPropertySource; `MatDatepickerIntl` en `shared/forms/datepicker-intl.ts`.

**Conocidos en la SPEC (no reportar como desvío del código):**
- 05 §6 dice "19 filas" en `usage_type_vehicle_types`, la matriz da 17; el código carga 17.
- Códigos postales de clientes 901–903 (C1043, B1754, B7600) no están en 05 §9.1.

**Why:** el usuario los aprobó en el plan de la etapa 0 (2026-12-10).
**How to apply:** en la revisión de etapa 1 y 7, chequear que lo diferido se haya hecho; no volver a reportar lo conocido salvo que la SPEC ya se haya corregido y el código no.
