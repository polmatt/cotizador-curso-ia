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
4. Comentá en Jira el plan aprobado (ver "Seguimiento en Jira", al final).

## 4. Implementar

Delegá en el agente `implementador`. Si el ticket toca backend y frontend, mandale una tarea para cada parte. Pasale el `.md`, las secciones de la SPEC y el plan aprobado. Si vuelve con preguntas, traémelas.

Cuando termine, comentá en Jira qué se implementó: archivos y criterios con test.

## 5. Probar

Delegá en el agente `tester`. Si algo falla, devolvele las fallas al `implementador` y volvé a probar. Si después de 3 vueltas sigue fallando, pará, comentá en Jira qué sigue fallando y mostrame el estado.

Cuando pase, comentá en Jira el resultado: cantidad de tests, build y trazabilidad.

## 6. Revisar

Delegá en el agente `revisor-spec` la revisión de los cambios contra la SPEC y contra el `.md` del ticket. Los hallazgos bloqueantes vuelven al paso 4, y después se repite el paso 5.

Cuando no queden bloqueantes, comentá en Jira el resultado de la revisión y las correcciones que se hicieron.

## 7. Cerrar

Cuando se cumpla la definición de terminado (06 §12):

1. Mostrame un resumen: criterios cubiertos (ID → test), resultado de los tests, hallazgos de la revisión y decisiones que hayas tomado. Al final, preguntame **cuántas horas cargar** en el ticket. No las calcules ni las inventes: son horas que se le imputan a una persona. Seguí con los puntos siguientes mientras respondo.
2. Hacé el commit solo con los archivos del ticket: `git add <archivos>` y `git commit -m "$ARGUMENTS: <resumen>"`.
3. Subí la rama y abrí el PR contra `master`: `git push -u origin <rama>` y `gh pr create --base master --title "$ARGUMENTS: <resumen>" --body-file <archivo>`. El cuerpo es el resumen del punto 1 más el link al ticket.
4. Comentá en Jira que el PR está abierto, con su link, y que se espera la CI.
5. Esperá la CI con `gh pr checks <número> --watch`. Si falla, comentá en Jira qué falló y volvé al paso 4.
6. Con la CI en verde, publicá el comentario final: el resumen del punto 1 y el link al PR.
7. Cargá las horas que te dije: `python scripts/jira.py worklog $ARGUMENTS "<tiempo>" --comment "$ARGUMENTS: <resumen>"`. El tiempo va en formato Jira: `30m`, `2h`, `1h 30m`. Si todavía no te respondí, esperá la respuesta: hay flujos de Jira que no permiten pasar a revisión sin horas cargadas.
8. Corré `python scripts/jira.py transition $ARGUMENTS "En revisión" "In Review" "Code Review"`. Si ninguno está disponible, el script muestra los estados disponibles: pasámelos y seguí.
9. Pasame el link del PR. **No lo mergees**: lo mergeo yo.

## Seguimiento en Jira

Cada comentario se escribe en `.tickets/$ARGUMENTS/<n>-<etapa>.md` (por ejemplo `1-plan.md`, `2-implementacion.md`) y se publica con `python scripts/jira.py comment $ARGUMENTS --file <archivo>`. Son cortos: una línea de título con la etapa y tres o cuatro viñetas. No pegues código ni salidas largas. Si un comentario no se puede publicar, avisame y seguí: el seguimiento no frena el ticket.
