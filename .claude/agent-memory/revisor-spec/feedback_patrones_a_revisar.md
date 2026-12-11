---
name: patrones-a-revisar
description: Patrones de desvío o riesgo que aparecieron en etapas anteriores y conviene revisar primero en cada etapa
metadata:
  type: feedback
---

Patrones detectados (con la etapa en que aparecieron):

- **Excepciones 4xx de Spring que caen en el catch-all 500** (etapa 0; en etapa 2 se agregaron a 03 §8 `MethodArgumentTypeMismatchException` → 400, `NoResourceFoundException` → 404, `HttpMediaTypeNotSupportedException` → 415). Sigue sin cubrir `HttpMediaTypeNotAcceptableException` (`Accept: application/xml`) al cierre de la etapa 5. En cada etapa verificar con un test de API real que todo parámetro o campo numérico mal formado dé 400 INVALID_VALUE.
- **Rutas con variable que tapan el 405** (etapa 5): al agregar `GET /api/quotes/{number}`, `GET /api/quotes/calculate` pasó de 405 a 404 QUOTE_NOT_FOUND (Spring elige el patrón que coincide en método). En etapa 6 revisar `GET /api/quotes/{n}/policy` y similares contra 02 §1 ("métodos no definidos → 405").
- **Instantes con fracción de segundo en el JSON** (etapa 5): `clock.instant()` sin truncar da `createdAt` con nanos/micros en producción (02 §1 pide `2026-11-20T10:00:00-03:00`), y la respuesta del POST (en memoria, nanos) difiere del GET (base, micros). Los tests no lo ven porque `MutableClock` está en segundos exactos. Revisar `issued_at` de pólizas en etapa 6 (el JWT sí trunca, etapa 1).
- **"Hoy" y "ahora" leídos dos veces del reloj** (etapa 5): `clock.instant()` y `LocalDate.now(clock)` por separado pueden caer en días distintos a medianoche (01 §3.10: `quote_date` = fecha de `created_at`). Derivar la fecha del mismo instante; revisar `issue_date`/`issued_at` en etapa 6.
- **Tests de API y token** (etapa 1–2): el helper `obtainToken()`/`obtainToken(email)`/`bearer()` vive en `ApiTestBase`. Revisar que no se duplique y que los tests que mueven el reloj más de 8 h pidan un token nuevo (en etapas 3, 4 y 5 se hizo bien).
- **Aserciones Hamcrest que no verifican nada** (etapa 1, detectado en etapa 2): `jsonPath("$.token", not(empty()))` pasa con `""`. Con importes/tasas, `content().json(...)` no distingue `0.0010` de `0.001`: hace falta `containsString("\"monthlyRate\":0.0010")` o similar (en etapas 4 y 5 se hizo bien).
- **Datos de test que no distinguen la decisión** (etapa 4): para cada decisión de cálculo (P1, P2, P3, HALF_UP) verificar que algún test tenga datos donde las dos interpretaciones den resultados distintos.
- **Mensajes con parámetros sin valor** (etapa 0): verificar que todo uso de INSURED_AMOUNT_OUT_OF_RANGE y QUOTE_ALREADY_EMITTED pase los args (`MoneyFormatter.thousands`). Revisar QUOTE_ALREADY_EMITTED en la etapa 6.
- **BigDecimal de entrada sin acotar** (etapa 4): revisar que las operaciones costosas sobre importes de entrada vayan después de compararlos con el rango (en etapa 5 OK: `setScale` después del rango).
- **Comentarios en migraciones que copian datos de la SPEC** (etapa 0): revisar comentarios y datos de SQL antes del primer commit.
- **Decisiones (del plan o del implementador) que no quedan escritas en la SPEC** (etapas 2 a 5, y 7): chequear siempre que cada comportamiento observable nuevo tenga su línea en 02/03/04 y que no contradiga otra sección. En etapa 7, decisiones aprobadas por el usuario (no usar `/api/auth/me`, `createdAt` en `-0300`) quedaron sin escribir y 02 §3 sigue diciendo que `/me` "sirve para que el frontend valide la sesión al recargar".
- **IDs de criterio en tests que no son del criterio** (etapas 5 y 7): un test de una regla de la SPEC sin CA (p. ej. desempate por `id`; en etapa 7, la fila de la tabla con Enter de 04 §4.5) se etiquetó con un CA existente. Revisar que el ID del `@DisplayName`/`it` corresponda al escenario del criterio.
- **Rules o secciones de la SPEC que quedan desactualizadas al cambiar otra sección** (etapas 6 y 7): 03 §8 admitió `QuoteExpiredException` pero `rules/backend.md` no; en etapa 7, 04 §6 pasó a poner textos fijos en `labels.ts` pero 04 §1 sigue diciendo "textos de códigos (§7)", y 04 §2 ("no colores fijos") choca con §7 ("verde propio"); en el ticket BLZAPI-303, un texto fijo nuevo (título) se ubicó en `shared/app-title.ts` (04 §3) pero 04 §6 enumera los textos fijos y dice "Están en `labels.ts`", y el árbol de 04 §1 no lo lista. En tickets chicos, revisar 04 §1 (árbol), §6 (lista de textos fijos) y README §7 (columna SPEC). Cuando una etapa cambia la SPEC, buscar las otras menciones del mismo tema (rules y otras secciones).
- **Frontend: `computed` que lee la hora** (etapa 7): `computed(() => … Date.now())` queda memorizado (Date no es un signal); el vencimiento solo se detecta por el 401 del interceptor. La SPEC 04 §3 lo pide así; revisar que siga habiendo otra vía (interceptor) que cubra P13.
- **Frontend: presupuesto del bundle inicial** (etapa 7): providers eager en `app.config` (datepicker, snackbar en interceptores) llevan el inicial a ~792 kB (> 500 kB de aviso). `ng build` pasa con warning; revisar que no llegue al error de 1 MB.
- **Detalles de DTO que se reutilizan sin quedar escritos en la sección que los usa** (etapas 5 y 6): `customer.age` a hoy quedó escrito en 02 §6.5 pero no en §7.2, que solo remite a §4. Revisar que cada DTO compuesto diga de dónde sale cada campo.
- **Redistribución de criterios entre etapas** (etapas 3, 4 y 5): README §6 reparte criterios de un área entre etapas, pero 06 §12 cuenta por área. Al cerrar cada etapa, contar contra README §6.

**Why:** son fallas que pasan los tests (no hay CA que las cubra) y se repiten al agregar endpoints.
**How to apply:** revisarlos primero en cada etapa, antes del resto de la checklist. Ver también [[diferidos-y-conocidos]].
