# 04 — Frontend

> Angular 22 (standalone components, signals, reactive forms, sin `zone.js`) · Angular Material 22 (Material 3) · Material Symbols. Consume **solo** el contrato de [02-api.md](02-api.md). Nunca calcula precios (manual 7.1).

---

## 1. Estructura

```
frontend/
├── proxy.conf.json            /api → http://localhost:8080
└── src/
    ├── styles.scss            tema de Angular Material (§2) y estilos globales
    └── app/
        ├── app.config.ts      providers (router, http + interceptores, Material, locale)
        ├── app.routes.ts
        ├── core/
        │   ├── api/           api.models.ts (interfaces del contrato), auth.api.ts,
        │   │                  customer.api.ts, catalog.api.ts, quote.api.ts, policy.api.ts
        │   ├── auth/          auth.store.ts, auth.guard.ts, auth.interceptor.ts
        │   └── errors/        api-error.ts, error.interceptor.ts
        ├── shared/
        │   ├── validators/    document.validator.ts, plate.validator.ts, range.validator.ts
        │   ├── pipes/         ars.pipe.ts, rate.pipe.ts, factor.pipe.ts
        │   ├── forms/         amount-input.directive.ts (suma asegurada, §2),
        │   │                  error-state.matcher.ts (cuándo se ven los errores, §6)
        │   ├── labels.ts      textos de códigos (§7) y textos fijos de pantalla (§6)
        │   ├── app-title.ts   título de la aplicación (§3)
        │   └── components/    quote-summary (bloques de solo lectura que comparten cotización y póliza),
        │                      alert (errores de negocio), status-chip (estado)
        ├── layout/            shell (encabezado con el nombre del productor y "Salir")
        └── features/
            ├── login/
            ├── quotes/        quote-list/, quote-new/, quote-detail/, emit-policy-dialog/
            └── policies/      policy-detail/
```

- Los nombres de archivo siguen la guía de estilo de Angular 22: sin el sufijo `.component` (`shell.ts`, `quote-new.ts`).
- `api.models.ts` copia **exactamente** los nombres y tipos de 02-api (`QuoteInput`, `QuoteCalculation`, `QuoteDetail`, `QuoteListItem`, `PolicyDetail`, `CustomerResponse`, `ApiError`…). Los importes son `number`.
- Los servicios `*.api.ts` solo hacen llamadas HTTP; no tienen estado.
- El estado de cada pantalla vive en el componente, con `signal`/`computed`. La app no usa `zone.js` (es el modo por defecto de Angular 22), así que todo estado que se muestre en una plantilla tiene que ser un signal o venir de un `async`/`toSignal`.

---

## 2. Configuración

- `LOCALE_ID = 'es-AR'` con `registerLocaleData(localeEsAr)`.
- `provideHttpClient(withInterceptors([authInterceptor, errorInterceptor]))`.
- **Tema** (`styles.scss`): Material 3 con `@include mat.theme((color: (primary: mat.$azure-palette, theme-type: light), typography: Roboto, density: 0))`. Los colores propios (alertas, chips de estado) usan los tokens del sistema (`--mat-sys-*`), no colores fijos. La única excepción es el verde de `status-success` (§7), que Material 3 no trae y se define como variable en `styles.scss`.
- **Fechas** (datepicker): adaptador de `date-fns` con `provideDateFnsAdapter(…)` de `@angular/material-date-fns-adapter` y `{ provide: MAT_DATE_LOCALE, useValue: es }` (locale `es` de `date-fns`: la semana empieza el lunes). Formato de entrada y de muestra `dd/MM/yyyy`. Los textos del calendario se traducen con un `MatDatepickerIntl` propio en español. Al enviar a la API, la fecha se convierte con `format(date, 'yyyy-MM-dd')`.
- **Errores de los campos**: `{ provide: ErrorStateMatcher, useClass: TouchedOrDirtyErrorStateMatcher }` (ver §6).
- **Avisos**: `MatSnackBar`. Como el snackbar se abre sobre la capa global de Angular Material, sigue visible al cambiar de ruta. Duración 5 segundos, con acción "Cerrar".
- Íconos: fuente Material Symbols Outlined, con `<mat-icon>`.

**Componentes de Angular Material**

| Uso | Componente |
| --- | --- |
| Texto, email, documento, patente | `mat-form-field` (`appearance="outline"`) + `matInput` |
| Contraseña | `matInput` con `type="password"` |
| Desplegables | `mat-select` |
| Suma asegurada | `matInput` + directiva `appAmountInput` y prefijo `<span matTextPrefix>$&nbsp;</span>`. La directiva muestra el número con separador de miles `es-AR` (`10.800.000`, hasta 2 decimales) y entrega al control un `number` (o `null` si está vacío). Acepta `.` como separador de miles y `,` como decimal. |
| Fecha de inicio | `matInput` + `mat-datepicker` (`[min]`, `[max]`) |
| Listado | `mat-table` |
| Estado | `app-status-chip` (un `mat-chip` sin interacción, color según §7) |
| Diálogo de emisión | `MatDialog` (`mat-dialog-title`, `mat-dialog-content`, `mat-dialog-actions`) |
| Errores de negocio en pantalla | `app-alert`: bloque con `role="alert"`, ícono `error` y colores `--mat-sys-error-container` / `--mat-sys-on-error-container` (Angular Material no trae un componente de alerta) |
| Avisos de éxito y error inesperado | `MatSnackBar` |
| Bloques del formulario | `mat-card` con título |
| Botones | Acción principal `matButton="filled"`; secundaria (Buscar, Cancelar) `matButton="outlined"`; Salir `matButton` (texto) |

---

## 3. Rutas y sesión

| Ruta | Pantalla | Guard |
| --- | --- | --- |
| `/login` | Ingreso | Si ya hay sesión, redirige a `/quotes` |
| `/quotes` | Mis cotizaciones | `authGuard` |
| `/quotes/new` | Nueva cotización | `authGuard` |
| `/quotes/:number` | Detalle de cotización | `authGuard` |
| `/policies/:number` | Detalle de póliza | `authGuard` |
| `''` y `**` | Redirigen a `/quotes` | — |

- **`AuthStore`**: guarda `token`, `expiresAt` y `producer` en `localStorage` (clave `cotizador.session`) y los expone como signals. `isLoggedIn()` es un método (no un `computed`, porque la hora no es un signal) que devuelve `token && expiresAt > ahora` con la hora del momento en que se llama; así el guard detecta un token vencido con la pestaña abierta (P13).
- **`authGuard`**: si no hay sesión válida, navega a `/login`.
- **`authInterceptor`**: agrega `Authorization: Bearer …` a toda petición a `/api`, salvo `/api/auth/login`.
- **`errorInterceptor`**: convierte la respuesta de error en `ApiError`. Si recibe `401 UNAUTHENTICATED`, limpia la sesión y navega a `/login`. Si recibe un error de red o un 500, muestra un aviso (snackbar) con "Ocurrió un error inesperado".
- **Salir** (en el encabezado): limpia la sesión y navega a `/login`.
- **Título de la aplicación** (manual §9): está en una constante `APP_TITLE` en `shared/`. La usan la tarjeta de ingreso y el encabezado, y va como `title` en las rutas `/login` y del shell para que el router lo ponga en `document.title`. `index.html` tiene el mismo texto para la carga inicial.

---

## 4. Pantallas

### 4.1. Ingreso (`/login`) — manual 5.1

- Campos: **Email** y **Contraseña**, ambos obligatorios.
- Botón **Ingresar**, deshabilitado mientras falte un campo o haya una petición en curso.
- `401 INVALID_CREDENTIALS` → `app-alert` con `message` ("Usuario o contraseña incorrectos"). El usuario se queda en `/login`.
- OK → guarda la sesión y navega a `/quotes`.

### 4.2. Nueva cotización (`/quotes/new`) — manual 5.2

Un único formulario reactivo con tres bloques (`mat-card`), en este orden.

#### Bloque 1 — Cliente

| Campo | Control | Validación en el front |
| --- | --- | --- |
| Tipo de documento | `mat-select` DNI / CUIT | Obligatorio |
| Número | `matInput` | Obligatorio; formato C3/C4 con `documentValidator` (incluye dígito verificador del CUIT) |

- Botón **Buscar** (también con Enter en el campo número). Si el formato es inválido, muestra "El número de documento no es válido" **sin llamar a la API**.
- `200` → muestra los datos del cliente como **texto de solo lectura**, no como inputs (C6):
  - Persona: Nombre, Apellido, Fecha de nacimiento (`dd/MM/yyyy`), Edad.
  - Empresa: Razón social.
  - Ambos: Email, Teléfono, Domicilio, Localidad, Provincia.
- `404 CUSTOMER_NOT_FOUND` → "Cliente no encontrado".
- Persona con `age < 18` → muestra los datos y el mensaje "El cliente debe ser mayor de 18 años" (C5, P9).
- **Los bloques 2 y 3 quedan deshabilitados** si no hay cliente encontrado o si es menor de edad.
- Si se cambia el tipo o el número de documento, se borran el cliente mostrado y el resultado, y los bloques 2 y 3 se deshabilitan hasta buscar de nuevo.

#### Bloque 2 — Vehículo

| Orden | Campo | Control | Opciones (endpoint) |
| --- | --- | --- | --- |
| 1 | Tipo de vehículo | `mat-select` | `/catalog/vehicle-types` |
| 2 | Año de fabricación (V2: la etiqueta dice "de fabricación") | `mat-select` | `/catalog/years` |
| 3 | Marca | `mat-select` | `/catalog/brands?vehicleType&year` (necesita tipo y año) |
| 4 | Modelo | `mat-select` | `/catalog/models?vehicleType&year&brandId` |
| 5 | Versión | `mat-select` | `/catalog/versions?modelId` |
| 6 | Tipo de uso | `mat-select` | `/catalog/usage-types?vehicleType` (necesita tipo) |
| 7 | Patente | `matInput`, `maxlength=6`, se convierte a mayúsculas al escribir | `plateValidator` |

Cada campo está deshabilitado hasta que tenga los datos que necesita para cargar sus opciones.

**Cascada (V4).** Si cambia un campo, se vacían los que dependen de él:

| Cambia | Se vacía | Se vuelve a cargar |
| --- | --- | --- |
| Tipo de vehículo | Marca, Modelo, Versión, Tipo de uso, Suma asegurada | Marcas (si hay año), Tipos de uso |
| Año | Marca, Modelo, Versión, Suma asegurada | Marcas (si hay tipo) |
| Marca | Modelo, Versión, Suma asegurada | Modelos |
| Modelo | Versión, Suma asegurada | Versiones |
| Versión | Suma asegurada | Valuación |
| Tipo de uso, Patente | — | — |

El año **no** se vacía al cambiar el tipo, porque sus opciones no dependen de él (P12).

#### Bloque 3 — Plan y suma asegurada

| Campo | Control | Comportamiento |
| --- | --- | --- |
| Plan | `mat-select` con `/catalog/plans` | Cada `mat-option` muestra el nombre y, debajo, la `description`. Una vez elegido, el campo muestra solo el nombre (`mat-select-trigger`) |
| Suma asegurada | `matInput` + `appAmountInput` | Al elegir la versión se llama a `/valuations?versionId&year`: se muestran "Mínimo $ 8.640.000 · Máximo $ 12.960.000" y se carga `suggestedAmount` en el campo. Se valida el rango con `rangeValidator` (S5) |

- `422 NO_VALUATION` → "No hay valuación disponible para este vehículo", y la suma asegurada y Cotizar quedan deshabilitados (S6).
- Fuera de rango → "La suma asegurada debe estar entre $ 8.640.000 y $ 12.960.000".

#### Botones y resultado

| Botón | Visible / habilitado | Acción |
| --- | --- | --- |
| **Cotizar** | Siempre visible. Habilitado si el formulario es válido, hay cliente apto, hay valuación y no hay una petición en curso | `POST /api/quotes/calculate` con el `QuoteInput` del formulario. Muestra el resultado (abajo) |
| **Guardar cotización** | Visible **solo** si hay un resultado vigente (Q1) | `POST /api/quotes` con el **mismo** `QuoteInput`. OK → aviso (snackbar) "Cotización COT-2026-000001 guardada" y navega a `/quotes/COT-2026-000001` |

- **Cualquier cambio** en un campo del formulario (incluido el tipo o el número de documento) borra el resultado, así que Guardar desaparece y hay que volver a cotizar (manual 5.2, Q1). Se implementa con una suscripción a `form.valueChanges` que hace `result.set(null)`.
- Si Cotizar o Guardar devuelven un error de negocio (404 o 422), se muestra su `message` en un `app-alert` sobre los botones. Si devuelven `VALIDATION_ERROR`, cada `fields[i]` se asigna al control con ese nombre (ver §6).

**Resultado (desglose)** — tabla de 3 columnas, igual que el manual 7.7:

| Paso | Cálculo | Resultado |
| --- | --- | --- |
| Base del plan | $ 10.800.000 × 0,25 % | $ 27.000,00 |
| × factor geográfico | × 1,20 | $ 32.400,00 |
| × factor de uso | × 1,00 | $ 32.400,00 |
| × factor de antigüedad | × 1,10 | $ 35.640,00 |
| × factor de edad | × 1,30 | **$ 46.332,00** prima mensual |
| Impuestos | $ 46.332,00 × 21 % | $ 9.729,72 |
| **Total mensual** | | **$ 56.061,72** |

Se arma con `breakdown`, `monthlyPremium`, `taxRate`, `taxAmount` y `totalAmount` de la respuesta. El frontend **no multiplica nada**.

### 4.3. Detalle de cotización (`/quotes/:number`) — manual 5.3

- `GET /api/quotes/:number`. `404` → "Cotización no encontrada" y un enlace a Mis cotizaciones.
- Encabezado: número, estado (`app-status-chip`), fecha de creación y fecha de vencimiento. La fecha de creación (`createdAt`) se muestra en hora argentina (`date:'dd/MM/yyyy':'-0300'`); las fechas sin hora se muestran sin conversión de zona.
- Bloques de solo lectura (`quote-summary`): cliente, vehículo (tipo, año, marca, modelo, versión, uso, patente), plan y suma asegurada, y el desglose completo (mismo formato que §4.2).
- Si `status = EMITTED`: "Póliza `POL-…`" con enlace a `/policies/POL-…`.
- **Emitir póliza**: habilitado **solo** si `status = CALCULATED` (E1). Con `EMITTED` o `EXPIRED` se ve deshabilitado.

**Diálogo Emitir póliza** (`emit-policy-dialog`)

- Se abre con `MatDialog.open(EmitPolicyDialog, { data: { quoteNumber }, width: '420px' })`. El detalle escucha `afterClosed()`: el diálogo devuelve `'reload'` cuando hay que recargar el detalle.
- `mat-datepicker` "Fecha de inicio": por defecto hoy; `[min]` = hoy; `[max]` = hoy + 30 días (E4).
- **Confirmar**: se deshabilita al hacer clic hasta tener la respuesta (evita el doble clic; el backend además lo garantiza, E2). Llama a `POST /api/quotes/:number/policy`. Mientras la petición está en curso, el diálogo tiene `disableClose = true`.
- OK → cierra el diálogo, aviso (snackbar) "Póliza POL-2026-000001 emitida correctamente" y navega a `/policies/POL-2026-000001`.
- Error (`409`, `422`) → muestra `message` en un `app-alert` dentro del diálogo. Si es `QUOTE_EXPIRED` o `QUOTE_ALREADY_EMITTED`, al cerrar el diálogo se recarga el detalle (el estado cambió).
- **Cancelar** cierra sin hacer nada.

### 4.4. Detalle de póliza (`/policies/:number`) — manual 5.4

- `GET /api/policies/:number`. `404` → "Póliza no encontrada".
- Muestra: número y estado (`app-status-chip`), fecha de inicio y de fin, número de cotización de origen (con enlace), cliente, vehículo, plan, suma asegurada, prima mensual, impuestos y total.

### 4.5. Mis cotizaciones (`/quotes`) — manual 5.5

- `GET /api/quotes`, en el orden que viene del backend (más reciente primero).
- Botón **Nueva cotización** → `/quotes/new`.
- `mat-table` con las columnas:

| Columna | Contenido | Ejemplo |
| --- | --- | --- |
| Número | `number` | COT-2026-000001 |
| Fecha | `createdAt` como `dd/MM/yyyy`, en hora argentina (`-0300`) | 20/11/2026 |
| Cliente | `customerName` | Lucía Fernández |
| Vehículo | tipo · marca modelo | Auto · Volkswagen Gol |
| Plan | `planName` | Terceros completo |
| Total mensual | `totalAmount` | $ 56.061,72 |
| Estado | `app-status-chip` | Calculada |

- Toda la fila es clickeable y lleva a `/quotes/:number`. También se puede abrir con el teclado: la fila tiene `tabindex="0"` y responde a Enter.
- Sin cotizaciones: "Todavía no tenés cotizaciones".

---

## 5. Validadores y formatos

Los validadores del front repiten las reglas del backend para dar respuesta inmediata. **El backend es la autoridad**: ante cualquier diferencia, gana la respuesta de la API.

| Validador | Regla | Mensaje |
| --- | --- | --- |
| `required` | Campo vacío (al salir del campo o al intentar enviar) | Completá este campo |
| `documentValidator(typeControl)` | DNI `^[0-9]{7,8}$`; CUIT `^[0-9]{2}-?[0-9]{8}-?[0-9]$` + dígito verificador (algoritmo de 03-backend §4.1) | El número de documento no es válido |
| `plateValidator` | `^[A-Z]{3}[0-9]{3}$` (después de pasar a mayúsculas) | La patente debe tener el formato ABC123 |
| `rangeValidator(min, max)` | `min <= valor <= max` | La suma asegurada debe estar entre $ [mín] y $ [máx] |

| Pipe | Entrada → salida |
| --- | --- |
| `ars` | `56061.72` → `$ 56.061,72` (`'1.2-2'`); con `ars:0` → `$ 8.640.000`. La suma asegurada (en el desglose y en los detalles) se muestra sin decimales si es entera (`$ 10.800.000`) y con 2 si tiene centavos (`$ 10.800.000,10`) |
| `rate` | `0.0025` → `0,25 %`; `0.21` → `21 %`; `0.001` → `0,10 %`. Sin decimales si el porcentaje es entero, con 2 si no |
| `factor` | `1.2` → `1,20` |
| `date` | `'dd/MM/yyyy'` |

---

## 6. Manejo de errores

| Situación | Dónde se muestra |
| --- | --- |
| Error de un campo (`fields[]` o validador local) | Debajo del campo, con `<mat-error>` |
| Error de negocio (404 o 422 de cotizar o guardar, 409 o 422 de emitir) | `app-alert` en el bloque o diálogo correspondiente, con el `message` de la API |
| 401 `UNAUTHENTICATED` | Redirige a `/login` |
| 500 o error de red | Aviso (snackbar) "Ocurrió un error inesperado" |

El front **muestra el `message` que manda la API** y no tiene su propio catálogo de mensajes de negocio. Las únicas excepciones son los validadores locales de §5, que usan los mismos textos, y los textos fijos de las pantallas que la API no manda, escritos en §4 y en el manual §9: "El cliente debe ser mayor de 18 años" (P9), "Cotización [número] guardada", "Póliza [número] emitida correctamente", "Todavía no tenés cotizaciones", "Mínimo $ [mín] · Máximo $ [máx]", "Ocurrió un error inesperado" (error de red) y "La fecha de inicio debe estar entre hoy y los próximos 30 días" (fecha escrita fuera del `[min]`/`[max]` del datepicker del diálogo Emitir; el envío no se bloquea y el backend también lo valida, E4). Están en `labels.ts`, salvo el título de la aplicación (manual §9), que está en `shared/app-title.ts` (§3).

**Cuándo se ve el error de un campo.** `<mat-error>` solo aparece cuando el `ErrorStateMatcher` lo indica. `TouchedOrDirtyErrorStateMatcher` muestra el error si el control es inválido y además se salió del campo (`touched`), se escribió en él (`dirty`) o se intentó enviar el formulario. Así, "Completá este campo" aparece al salir de un campo vacío (CA-UI-14) y el error de rango aparece mientras se escribe la suma (CA-UI-06).

**Errores de `fields[]`.** Para cada `fields[i]`, el componente hace `control.setErrors({ api: message })` y `control.markAsTouched()`, y el `<mat-error>` muestra ese `message`. El error se borra solo cuando el usuario cambia el valor.

---

## 7. Textos de códigos (`labels.ts`)

| Código | Texto |
| --- | --- |
| `AUTO` / `MOTO` / `CAMIONETA` / `CAMION` | Auto / Moto / Camioneta / Camión |
| `CALCULATED` / `EMITTED` / `EXPIRED` (cotización) | Calculada / Emitida / Vencida |
| `ACTIVE` / `EXPIRED` (póliza) | Activa / Vencida |
| `PLAN_BASE` | Base del plan |
| `ZONE` / `USAGE` / `VEHICLE_AGE` / `DRIVER_AGE` | × factor geográfico / × factor de uso / × factor de antigüedad / × factor de edad |

Color de `app-status-chip` (clases CSS sobre tokens de Material 3): Calculada → `status-info` (`--mat-sys-primary-container`); Emitida y Activa → `status-success` (verde propio, definido como variable en `styles.scss`); Vencida → `status-neutral` (`--mat-sys-surface-container-high`).

Los nombres de planes y usos vienen de la API (no se duplican).

---

## 8. Tests

- Runner: **Vitest** (el runner por defecto de Angular 22, con el builder `@angular/build:unit-test`).
- Tests de componentes con `TestBed`, `provideHttpClientTesting()` y `HttpTestingController` (las respuestas se simulan con los JSON de 02-api).
- Los componentes de Angular Material se manejan con sus **harnesses** (`TestbedHarnessEnvironment`): `MatSelectHarness`, `MatInputHarness`, `MatDatepickerInputHarness`, `MatButtonHarness`, `MatSnackBarHarness` y, para el diálogo, `MatDialogHarness` con `documentRootLoader`. No se buscan clases internas de Material en el DOM.
- La fecha "hoy" se fija con `vi.useFakeTimers({ toFake: ['Date'] })` y `vi.setSystemTime(new Date(2026, 10, 20, 10, 0))`. Solo se simula `Date`, para no frenar los timers que usan Material y `HttpTestingController`.
- **Cada test lleva el ID del criterio** en su descripción: `it('CA-UI-05 — cambiar el año vacía marca, modelo, versión y suma', …)`.
- Los validadores y pipes de `shared/` tienen tests unitarios propios.
- `ng test --watch=false` ejecuta todo.
