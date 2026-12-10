---
name: patrones-a-revisar
description: Patrones de desvío o riesgo que aparecieron en etapas anteriores y conviene revisar primero en cada etapa
metadata:
  type: feedback
---

Patrones detectados (con la etapa en que aparecieron):

- **Excepciones 4xx de Spring que caen en el catch-all 500** (etapa 0; en etapa 2 se agregaron a 03 §8 `MethodArgumentTypeMismatchException` → 400, `NoResourceFoundException` → 404, `HttpMediaTypeNotSupportedException` → 415). Sigue sin cubrir `HttpMediaTypeNotAcceptableException` (`Accept: application/xml`) al cierre de la etapa 4. En cada etapa verificar con un test de API real que todo parámetro o campo numérico mal formado dé 400 INVALID_VALUE (en etapa 4 se agregó el de `versionId=x`).
- **Tests de API y token** (etapa 1–2): el helper `obtainToken()`/`bearer()` vive en `ApiTestBase`. Revisar que no se duplique y que los tests que mueven el reloj más de 8 h pidan un token nuevo (en etapas 3 y 4 se hizo bien).
- **Aserciones Hamcrest que no verifican nada** (etapa 1, detectado en etapa 2): `jsonPath("$.token", not(empty()))` pasa con `""`. Con importes/tasas, `content().json(...)` no distingue `0.0010` de `0.001`: hace falta `containsString("\"monthlyRate\":0.0010")` o similar (en etapa 4 se hizo bien con `expectBreakdown`/`expectTotals`).
- **Datos de test que no distinguen la decisión** (etapa 4): ningún CA-CALC distingue "impuestos sobre la prima redondeada" (P2) de "sobre la prima sin redondear"; el test unitario extra usaba un caso exacto (2500 × 0,0010). Para cada decisión de cálculo (P1, P2, P3, HALF_UP) verificar que algún test tenga datos donde las dos interpretaciones den resultados distintos.
- **Mensajes con parámetros sin valor** (etapa 0): verificar que todo uso de INSURED_AMOUNT_OUT_OF_RANGE y QUOTE_ALREADY_EMITTED pase los args (`MoneyFormatter.thousands`). En etapa 4 OK; revisar QUOTE_ALREADY_EMITTED en la etapa 6.
- **BigDecimal de entrada sin acotar** (etapa 4): `insuredAmount` con exponente enorme (`1e500000000`) pasa "> 0 y ≤ 2 decimales" y luego `setScale(2)` materializa el número (CPU/memoria). Revisar que las operaciones costosas sobre importes de entrada vayan después de compararlos con el rango (en la etapa 5 se reutiliza el mismo service).
- **Comentarios en migraciones que copian datos de la SPEC** (etapa 0): revisar comentarios y datos de SQL antes del primer commit.
- **Decisiones (del plan o del implementador) que no quedan escritas en la SPEC** (etapas 2, 3 y 4): la de etapa 3 (año fuera de rango en catálogos → `[]`) quedó escrita en 02 §5. En etapa 4 quedaron sin escribir: `BusinessException.validation(fields)` (03 §8), "vacío incluye solo espacios", `10.100` aceptado como "hasta 2 decimales", `documentType` inválido → no se evalúa el número, y un error de deserialización del body informa solo ese campo (contradice "todos juntos" de 02 §6.1). Chequear siempre que cada comportamiento observable nuevo tenga su línea en 02/03 y que no contradiga otra sección.
- **Redistribución de criterios entre etapas** (etapas 3 y 4): README §6 reparte criterios de un área entre etapas, pero 06 §12 cuenta por área. Al cerrar cada etapa, contar contra README §6.

**Why:** son fallas que pasan los tests (no hay CA que las cubra) y se repiten al agregar endpoints.
**How to apply:** revisarlos primero en cada etapa, antes del resto de la checklist. Ver también [[diferidos-y-conocidos]].
