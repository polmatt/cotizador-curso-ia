---
paths:
  - "backend/src/main/resources/db/**"
  - "backend/src/test/resources/db/**"
  - "backend/src/main/resources/application*.yml"
  - "backend/src/test/resources/application*.yml"
  - "docker-compose.yml"
---

# Base de datos: decisiones

Resumen de lo decidido. El detalle está en `docs/spec/01-modelo-de-datos.md` y `05-datos-iniciales.md`.

- PostgreSQL 16. El esquema lo crea **solo Flyway**; Hibernate únicamente valida (`ddl-auto: validate`).
- Convenciones (01 §1): tablas y columnas en inglés, `snake_case` y en plural. PK `BIGINT GENERATED ALWAYS AS IDENTITY`, salvo las tablas de códigos (`zones`, `plans`, `usage_types`). Importes `NUMERIC(15,2)`; tasas y factores `NUMERIC(7,4)`. `DATE` para fechas y `TIMESTAMPTZ` para instantes. Enums como `VARCHAR` con `CHECK`. Claves foráneas con `ON DELETE RESTRICT`.
- Migraciones V1 a V4 con el contenido de 01 §4. Los datos son **exactamente** los de 05, con ids fijos (`OVERRIDING SYSTEM VALUE`) y las identidades reiniciadas al final de cada script.
- Una migración commiteada **no se edita**: el cambio va en una nueva `V5__…` (lo bloquea un hook).
- Los datos solo para tests van en `backend/src/test/resources/db/testdata/V1000__test_data.sql` (05 §9).
- Contraseñas: solo el hash BCrypt (costo 10). La contraseña en claro no aparece en ningún SQL.
- `docker-compose.yml`: imagen `postgres:16`, la misma versión mayor que usa Testcontainers. Base, usuario y contraseña `cotizador`, que son los valores por defecto de `application.yml` (03 §3.2).
- Zona horaria de la conexión: `America/Argentina/Buenos_Aires`.
