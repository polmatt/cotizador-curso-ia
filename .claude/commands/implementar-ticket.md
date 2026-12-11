---
description: Implementa un ticket de Jira a partir de su .md adjunto (plan, código, tests, revisión, PR y comentario en Jira)
argument-hint: <clave de Jira, por ejemplo COT-12>
disable-model-invocation: true
---

Implementá el ticket **$ARGUMENTS** de Jira.

El flujo es permisivo: no importa el tipo de issue, el sprint ni la versión. Todo ticket sale de `master`.

## 1. Traer el ticket

1. Corré `python scripts/jira.py get $ARGUMENTS`.
   - Código 2: faltan las variables de entorno `JIRA_*`. Pará y avisame.
   - Código 1: mostrame el mensaje y pará (ticket inexistente, sin `.md`, token vencido…).
2. Leé el `.md` que descargó (campo `markdown` de la salida). Es el pedido; el resumen y la descripción del ticket son contexto.
3. Revisá el punto de partida: `git status` sin cambios pendientes y `master` al día (`git checkout master` y `git pull --ff-only`). Si no se cumple, avisame antes de seguir.

## 2. Planificar

Leé las partes de la SPEC que toca el pedido (`docs/spec/README.md`, `01` a `06`, `docs/manual-funcional.md`) y presentame un plan corto con:

- qué pide el ticket, en dos o tres líneas;
- los cambios a la SPEC que hacen falta. Si el pedido cambia el comportamiento, **primero se cambia la SPEC** (CLAUDE.md). Si agrega criterios, van en `06` con IDs nuevos (un ID nunca se reutiliza);
- los archivos que vas a crear o cambiar;
- una tabla criterio → test que lo va a cubrir;
- los huecos o contradicciones, entre el `.md` y la SPEC o dentro del `.md`, como preguntas.

**Esperá mi aprobación antes de escribir código.**

## 3. Rama

1. Creá la rama desde `master`: `git checkout -b $ARGUMENTS-<resumen-corto-en-kebab-case>`.
2. Corré `python scripts/jira.py transition $ARGUMENTS "En curso" "In Progress"`. Si ninguno de esos estados existe, el script no hace nada y se sigue.
3. Aplicá los cambios a la SPEC que aprobé.

## 4. Implementar

Delegá en el agente `implementador`. Si el ticket toca backend y frontend, mandale una tarea para cada parte. Pasale el `.md`, las secciones de la SPEC y el plan aprobado. Si vuelve con preguntas, traémelas.

## 5. Probar

Delegá en el agente `tester`. Si algo falla, devolvele las fallas al `implementador` y volvé a probar. Si después de 3 vueltas sigue fallando, pará y mostrame el estado.

## 6. Revisar

Delegá en el agente `revisor-spec` la revisión de los cambios contra la SPEC y contra el `.md` del ticket. Los hallazgos bloqueantes vuelven al paso 4, y después se repite el paso 5.

## 7. Cerrar

Cuando se cumpla la definición de terminado (06 §12):

1. Mostrame un resumen: criterios cubiertos (ID → test), resultado de los tests, hallazgos de la revisión y decisiones que hayas tomado.
2. Hacé el commit solo con los archivos del ticket: `git add <archivos>` y `git commit -m "$ARGUMENTS: <resumen>"`.
3. Subí la rama y abrí el PR contra `master`: `git push -u origin <rama>` y `gh pr create --base master --title "$ARGUMENTS: <resumen>" --body-file <archivo>`. El cuerpo es el resumen del punto 1 más el link al ticket.
4. Esperá la CI con `gh pr checks <número> --watch`. Si falla, volvé al paso 4.
5. Escribí en `.tickets/$ARGUMENTS/comentario.md` el resumen y el link al PR, y publicalo: `python scripts/jira.py comment $ARGUMENTS --file .tickets/$ARGUMENTS/comentario.md`.
6. Corré `python scripts/jira.py transition $ARGUMENTS "En revisión" "In Review" "Code Review"`. Si ninguno existe, se sigue.
7. Pasame el link del PR. **No lo mergees**: lo mergeo yo.
