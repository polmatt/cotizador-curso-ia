---
name: patrones-a-revisar
description: Patrones de desvío o riesgo que aparecieron en etapas anteriores y conviene revisar primero en cada etapa
metadata:
  type: feedback
---

Patrones detectados (con la etapa en que aparecieron):

- **Catch-all de GlobalExceptionHandler convierte 4xx de Spring en 500** (etapa 0): `MethodArgumentTypeMismatchException` (query param numérico con texto, p. ej. `year=abc`, `brandId=x`), `NoResourceFoundException`, `HttpMediaTypeNotSupportedException` caen en `500 INTERNAL_ERROR`. 03 §8 no los lista. En etapas 2–3 (parámetros `year`, `brandId`, `modelId`, `versionId`) revisar si un tipo incorrecto da 400 VALIDATION_ERROR/INVALID_VALUE o 500, y si hay criterio que lo exija.
- **Mensajes con parámetros sin valor** (etapa 0): `ErrorCode.message()` sin args devuelve el `%s` literal y el fallback de QUOTE_ALREADY_EMITTED arma "(póliza )". Verificar que todo uso de INSURED_AMOUNT_OUT_OF_RANGE y QUOTE_ALREADY_EMITTED pase los args (con `MoneyFormatter.thousands`).
- **Comentarios en migraciones que copian datos de la SPEC** (etapa 0): V2 dice "(19 filas)" y carga 17. Las migraciones no se editan una vez commiteadas: revisar comentarios y datos de SQL antes del primer commit.

**Why:** son fallas que pasan los tests (no hay CA que las cubra) y se repiten al agregar endpoints.
**How to apply:** revisarlos primero en cada etapa, antes del resto de la checklist. Ver también [[diferidos-y-conocidos]].
