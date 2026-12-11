# Cambiar el título de la aplicación a "Cotizador Allianz"

## Qué se pide

El título que ve el productor pasa de **"Cotizador de seguros"** a **"Cotizador Allianz"**, en todos los lugares donde aparece hoy.

## Dónde aparece hoy

| Lugar | Archivo | Texto actual |
| --- | --- | --- |
| Pestaña del navegador (`<title>`) | `frontend/src/index.html` | Cotizador de seguros |
| Tarjeta de ingreso (`/login`) | `frontend/src/app/features/login/login.ts` | Cotizador de seguros |
| Encabezado de la app (shell, enlace a `/quotes`) | `frontend/src/app/layout/shell/shell.ts` | Cotizador de seguros |

## Cambios a la SPEC (antes que el código)

El título no figura hoy en el manual ni en la SPEC. Como los textos de la interfaz salen del manual, hay que agregarlo:

1. **`docs/manual-funcional.md` §9 (Mensajes al usuario)**: agregar la fila
   `| Título de la aplicación (pestaña, ingreso y encabezado) | Cotizador Allianz |`.
2. **`docs/spec/06-criterios-de-aceptacion.md` §11 (Interfaz — `UI`)**: agregar el criterio **CA-UI-16** (ver abajo).

## Criterio de aceptación

| ID | Regla | Pantalla | Acción | Resultado esperado |
| --- | --- | --- | --- | --- |
| CA-UI-16 | 9 | Ingreso y encabezado | (a) Abrir `/login`. (b) Ingresar y ver el encabezado. (c) Mirar el título del documento. | (a) La tarjeta de ingreso dice "Cotizador Allianz". (b) El encabezado dice "Cotizador Allianz" y lleva a `/quotes`. (c) `document.title` es "Cotizador Allianz". |

Cada parte del criterio tiene un test con `CA-UI-16` en el nombre.

## Fuera de alcance

- Los títulos de los documentos (`docs/manual-funcional.md`, `docs/spec/README.md`) y el nombre del repositorio.
- La clave de `localStorage` `cotizador.session` (04-frontend §3): no es un texto visible y cambiarla cerraría las sesiones abiertas.
- Logo, colores o cualquier otro cambio de marca.
- Backend: no tiene cambios.

## Definición de terminado

La de `06-criterios-de-aceptacion.md` §12: tests del frontend en verde, build sin errores y `python scripts/trazabilidad.py` con CA-UI-16 cubierto.
