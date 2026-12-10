---
description: Implementa una etapa de la SPEC de punta a punta (plan, código, tests, revisión y commit)
argument-hint: <número de etapa, 0 a 7>
disable-model-invocation: true
---

Implementá la **etapa $ARGUMENTS** del cotizador.

## 1. Entender

1. Leé `docs/spec/README.md` §6 y buscá la fila de la etapa $ARGUMENTS. Si no existe, pará y avisame.
2. Leé las secciones de la columna "Leer" y, en `docs/spec/06-criterios-de-aceptacion.md`, todos los criterios de la etapa. La etapa 0 no tiene criterios: su verificación es la que dice la tabla.
3. Revisá el punto de partida: `git status` sin cambios pendientes y las etapas anteriores terminadas. Si no se cumple, avisame antes de seguir.

## 2. Planificar

Presentame un plan corto con:

- los archivos que vas a crear o cambiar;
- una tabla criterio → test que lo va a cubrir;
- los huecos o contradicciones de la SPEC, como preguntas.

**Esperá mi aprobación antes de escribir código.**

## 3. Implementar

Delegá en el agente `implementador`. Si la etapa tiene backend y frontend, mandale una tarea para cada parte. Pasale el número de etapa, las secciones de la SPEC y el plan aprobado. Si vuelve con preguntas, traémelas.

## 4. Probar

Delegá en el agente `tester`. Si algo falla, devolvele las fallas al `implementador` y volvé a probar. Si después de 3 vueltas sigue fallando, pará y mostrame el estado.

## 5. Revisar

Delegá en el agente `revisor-spec` la revisión de los cambios contra la SPEC. Los hallazgos bloqueantes vuelven al paso 3, y después se repite el paso 4.

## 6. Cerrar

Cuando se cumpla la definición de terminado (06 §12):

1. Mostrame un resumen: criterios cubiertos (ID → test), resultado de los tests, hallazgos de la revisión y decisiones que hayas tomado.
2. Hacé el commit solo con los archivos de la etapa: `git add <archivos>` y `git commit -m "etapa $ARGUMENTS: <resumen>"`. **No hagas push.**
