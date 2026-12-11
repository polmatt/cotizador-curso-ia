# Cotizador de seguros de vehículos

Sistema para que los productores coticen seguros de vehículos y emitan pólizas. Se desarrolla con **Spec-Driven Development**: el código sale de la SPEC y se verifica contra ella.

## Documentación (fuente de verdad)

| Archivo | Qué tiene |
| --- | --- |
| `docs/spec/README.md` | **Empezá por acá.** Índice, stack, convenciones, decisiones (D*, P*) y etapas de desarrollo (§6) |
| `docs/spec/01` … `06` | Modelo de datos, contrato de la API, backend, frontend, datos iniciales y criterios de aceptación (CA-*) |
| `docs/manual-funcional.md` | Reglas de negocio (C1, V4, Q1…) y textos de la interfaz (§9). Si la SPEC lo contradice, gana el manual |
| `relevamiento.md` | Relevamiento original con el cliente |

No copies la SPEC en el código ni en otras notas: citá la sección (por ejemplo, `03-backend §7.2`).

## Stack

- `backend/`: Java 21 + Spring Boot 3.5, con el Maven wrapper (no hay Maven instalado).
- `frontend/`: Angular 22 + Angular Material, sin Angular CLI global (usar `npx ng`).
- `docker-compose.yml`: PostgreSQL 16. Docker Desktop tiene que estar corriendo (también para los tests de API).

## Comandos

| Qué | Comando |
| --- | --- |
| Base de datos | `docker compose up -d` |
| Tests del backend (unitarios y de API) | `cd backend && ./mvnw verify` |
| Levantar el backend | `cd backend && ./mvnw spring-boot:run` (necesita `APP_JWT_SECRET`) |
| Tests del frontend | `cd frontend && npx ng test --watch=false` |
| Build del frontend | `cd frontend && npx ng build` |
| Trazabilidad (cada CA-* tiene test) | `python scripts/trazabilidad.py` |
| Levantar el frontend | `cd frontend && npx ng serve` (el proxy manda `/api` a `localhost:8080`) |

## Cómo se trabaja

- **Por etapas** (SPEC README §6), con `/implementar-etapa <n>`. Una etapa está terminada cuando cumple la definición de terminado de `06-criterios-de-aceptacion.md` §12.
- **Por tickets de Jira**, con `/implementar-ticket <CLAVE>`: lee el `.md` adjunto al ticket y sigue los mismos pasos. Cada ticket va en su rama desde `master` (`<CLAVE>-<resumen>`), con commits `<CLAVE>: <resumen>` y un PR; el PR lo mergea el usuario. Los scripts de Jira (`scripts/jira.py`) toman las credenciales de las variables de entorno `JIRA_BASE_URL`, `JIRA_EMAIL` y `JIRA_API_TOKEN`, y no exigen sprint, versión ni tipo de issue.
- Cada criterio CA-* tiene al menos un test con su ID en el nombre.
- Si la SPEC no cubre algo o es ambigua, **preguntá; no supongas**. Si hay que cambiar el comportamiento, primero se cambia la SPEC y después el código.
- Las decisiones de cada parte están en `.claude/rules/` y se cargan solas al trabajar en esa carpeta.
- Agentes en `.claude/agents/`: `implementador` escribe el código, `tester` corre las pruebas y `revisor-spec` revisa contra la SPEC.
- Idioma: código, tablas y JSON en inglés. Textos de la interfaz en español rioplatense, exactamente como el manual. Commits en español: `etapa <n>: <resumen>` o `<CLAVE>: <resumen>`.
