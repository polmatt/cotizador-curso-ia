---
name: patrones-a-revisar
description: Patrones de desvío o riesgo que aparecieron en etapas anteriores y conviene revisar primero en cada etapa
metadata:
  type: feedback
---

Patrones detectados (con la etapa en que aparecieron):

- **Excepciones 4xx de Spring que caen en el catch-all 500** (etapa 0; en etapa 2 se agregaron a 03 §8 `MethodArgumentTypeMismatchException` → 400, `NoResourceFoundException` → 404, `HttpMediaTypeNotSupportedException` → 415). Siguen sin cubrir, p. ej., `HttpMediaTypeNotAcceptableException` (`Accept: application/xml`), más alcanzable desde la etapa 3 porque hay muchos GET. En cada etapa verificar con un test de API real (no solo unitario del handler) que todo parámetro numérico mal formado dé 400 INVALID_VALUE (en etapa 3 quedó sin test `versionId=x`).
- **Tests de API y token** (etapa 1–2): el helper `obtainToken()`/`bearer()` vive en `ApiTestBase` desde la etapa 2. Revisar que no se duplique y que los tests que mueven el reloj más de 8 h pidan un token nuevo (en etapa 3 se hizo bien).
- **Aserciones Hamcrest que no verifican nada** (etapa 1, detectado en etapa 2): `jsonPath("$.token", not(empty()))` pasa con `""` porque `empty()` es para colecciones. Para strings va `not(emptyString())` / `not(blankOrNullString())`. Con importes/tasas, `content().json(...)` no distingue `0.0010` de `0.001`: hace falta además `containsString("\"monthlyRate\":0.0010")` o similar.
- **Mensajes con parámetros sin valor** (etapa 0): `ErrorCode.message()` sin args devuelve el `%s` literal. Verificar que todo uso de INSURED_AMOUNT_OUT_OF_RANGE y QUOTE_ALREADY_EMITTED pase los args (con `MoneyFormatter.thousands`). Clave en etapa 4.
- **Comentarios en migraciones que copian datos de la SPEC** (etapa 0): V2 dice "(19 filas)" y carga 17. Revisar comentarios y datos de SQL antes del primer commit.
- **Decisiones aprobadas en el plan que no quedan escritas en la SPEC** (etapas 2 y 3): en la 2 se escribió después (commit `spec:` de 02 §2.1); en la 3 el diff solo tocó README §6 y quedaron sin escribir "año fuera de rango en catálogos → `[]`" (choca con 02 §2.2, que dice INVALID_VALUE para año fuera de rango) y "valuaciones con año fuera de rango → 422". Chequear siempre que cada comportamiento observable nuevo tenga su línea en 02/03 y que no contradiga otra sección.
- **Redistribución de criterios entre etapas** (etapa 3): README §6 reparte criterios de un área entre etapas, pero 06 §12 sigue diciendo "todos los criterios del área". Al cerrar cada etapa, contar contra README §6, no contra el área.

**Why:** son fallas que pasan los tests (no hay CA que las cubra) y se repiten al agregar endpoints.
**How to apply:** revisarlos primero en cada etapa, antes del resto de la checklist. Ver también [[diferidos-y-conocidos]].
