---
paths:
  - "backend/src/test/**"
  - "frontend/**/*.spec.ts"
---

# Tests: decisiones

Resumen de lo decidido. El detalle está en `docs/spec/06-criterios-de-aceptacion.md`, `03-backend.md` §9 y `04-frontend.md` §8.

- Cada criterio CA-* tiene **al menos un test con su ID en el nombre**: `@DisplayName("CA-CALC-01 — Ejemplo 1 del manual")` en el backend e `it('CA-UI-05 — …')` en el frontend.
- Los datos de entrada y los resultados esperados son **exactamente** los del criterio. Nunca se ajusta el valor esperado para que el test pase: si no coincide, el error está en el código, o en la SPEC y hay que preguntar.
- Prohibido desactivar o enfocar tests: `@Disabled`, `xit`, `fit`, `it.skip`, `it.only`, `describe.skip` (lo controla un hook).
- "Hoy" es 20/11/2026 10:00, hora argentina. En el backend, `MutableClock`. En el frontend, `vi.useFakeTimers({ toFake: ['Date'] })` y `vi.setSystemTime(new Date(2026, 10, 20, 10, 0))`.
- Backend, nivel API: `@SpringBootTest` con MockMvc, un solo contenedor `postgres:16` de Testcontainers, `TRUNCATE` y reloj reiniciados antes de cada test, y tarifas restauradas en `@AfterEach` (03 §9).
- Frontend: Vitest con `TestBed`, `HttpTestingController` y los harnesses de Angular Material. Las respuestas se simulan con los JSON de 02-api.
- No hay tests E2E (D16).
