---
name: patrones-a-revisar
description: Patrones de desvío o riesgo que aparecieron en etapas anteriores y conviene revisar primero en cada etapa
metadata:
  type: feedback
---

Patrones detectados (con la etapa en que aparecieron):

- **Excepciones 4xx de Spring que caen en el catch-all 500** (etapa 0; en etapa 2 se agregaron a 03 §8 `MethodArgumentTypeMismatchException` → 400, `NoResourceFoundException` → 404, `HttpMediaTypeNotSupportedException` → 415). Siguen sin cubrir, p. ej., `HttpMediaTypeNotAcceptableException` (`Accept: application/xml`). En etapas 3+ verificar con un test de API real (no solo unitario del handler) que `year=abc`, `brandId=x`, `versionId=x` den 400 INVALID_VALUE.
- **Tests de API y token** (etapa 1–2): el helper `obtainToken()`/`bearer()` vive en `ApiTestBase` desde la etapa 2. Revisar que no se duplique y que los tests que mueven el reloj más de 8 h pidan un token nuevo.
- **Aserciones Hamcrest que no verifican nada** (etapa 1, detectado en etapa 2): `jsonPath("$.token", not(empty()))` pasa con `""` porque `empty()` es para colecciones (lo comprobé con jshell). Para strings va `not(emptyString())` / `not(blankOrNullString())`. Al "limpiar" tests redundantes, verificar que la aserción que queda sea efectiva.
- **Mensajes con parámetros sin valor** (etapa 0): `ErrorCode.message()` sin args devuelve el `%s` literal y el fallback de QUOTE_ALREADY_EMITTED arma "(póliza )". Verificar que todo uso de INSURED_AMOUNT_OUT_OF_RANGE y QUOTE_ALREADY_EMITTED pase los args (con `MoneyFormatter.thousands`).
- **Comentarios en migraciones que copian datos de la SPEC** (etapa 0): V2 dice "(19 filas)" y carga 17. Las migraciones no se editan una vez commiteadas: revisar comentarios y datos de SQL antes del primer commit.
- **Decisiones aprobadas en el plan que no quedan escritas en la SPEC** (etapa 2): p. ej. `documentType` inválido → INVALID_VALUE y "un solo error por campo" en todas las VALIDATION_ERROR. Chequear que cada comportamiento observable nuevo tenga su línea en 02/03.

**Why:** son fallas que pasan los tests (no hay CA que las cubra) y se repiten al agregar endpoints.
**How to apply:** revisarlos primero en cada etapa, antes del resto de la checklist. Ver también [[diferidos-y-conocidos]].
