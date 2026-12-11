---
paths:
  - "frontend/**"
---

# Frontend: decisiones

Resumen de lo decidido. El detalle está en `docs/spec/04-frontend.md` y en el contrato `02-api.md`. Para el **cómo** se escribe Angular moderno está la skill `angular-developer`; si la skill choca con esta rule o con la SPEC, **gana la SPEC**.

## Stack

- Angular 22: standalone components, signals, sin `zone.js`. Angular Material 22 (Material 3). No se agregan otras librerías de UI sin cambiar antes la SPEC (D13).
- **Formularios: reactive forms** (04 §4.2). La skill recomienda Signal Forms para apps nuevas en v22, pero la SPEC eligió reactive forms. Si se quiere cambiar, primero se cambia la SPEC.
- Al crear el proyecto (etapa 0): `npx @angular/cli@22 new frontend --style=scss --routing --ssr=false --skip-git --ai-config=none` y después `npx ng add @angular/material`. La configuración de Claude ya está en la raíz.
- El código se genera con `npx ng generate …`. Los nombres de archivo no llevan el sufijo `.component`.

## Reglas

- El frontend **nunca calcula precios** (manual 7.1): solo muestra `breakdown`, `monthlyPremium`, `taxAmount` y `totalAmount` de la respuesta.
- `core/api/api.models.ts` copia **exactamente** 02-api. Si falta un campo, se cambia primero 02-api.
- Los servicios `*.api.ts` no tienen estado. El estado de cada pantalla vive en el componente, con `signal`/`computed`.
- Los componentes de Material son los de la tabla de 04 §2: `app-alert` para errores de negocio, `MatSnackBar` para avisos y `app-status-chip` para estados.
- Textos: se muestra el `message` que manda la API. Los únicos textos propios son los de los validadores (04 §5), las etiquetas (04 §7) y los textos fijos de pantalla que la API no manda (04 §6), en español rioplatense y exactamente como el manual §9.
- Formatos: fechas `dd/MM/yyyy`, importes `$ 56.061,72` (`es-AR`). A la API, fechas `yyyy-MM-dd`.
- Después de cambiar el frontend, `npx ng build` tiene que pasar.
