---
description: Reconciliación operativa del change tras implementación o pruebas, manteniendo el estado SDD consistente sin reemplazar a verify.
---

Objetivo
- Reflejar avances reales de implementación y pruebas en los artifacts del change y en el resumen operativo del proyecto.

Entradas mínimas
- `load-qopa-context`
- `tasks.json`
- `tests.json`
- `progress.md`
- `project-spec.json`
- `.devspace/traceability/index.json` si existe
- resultado real de implementación o de pruebas
- `QOPA_REPORT_JSON` si el paso previo lo produjo

Cuándo usarlo
- Cuando el workflow previo dejó avance real y quieres reconciliar artifacts.
- Cuando hubo ejecución parcial y necesitas reparar el estado del change.
- Cuando existe evidencia real del repo o del run, pero el resumen operativo no quedó consistente.
- No como paso obligatorio después de cada microcambio.

Qué debe sincronizar
1. Estado de tareas por `task_id`.
2. Estado de pruebas por `scenario_id`.
3. Nota de progreso con timestamp y resumen de avance.
4. Si aplica, resumen de ejecución en `execution-report.json`.
5. Estado operativo del change en `change.json` cuando haya evidencia suficiente.
6. Estado de historias de usuario relacionadas cuando el avance lo justifique.
7. Resumen operativo de trazabilidad en `project-spec.json.traceability`.

Qué NO debe hacer
- No debe declarar por sí solo un change como `verified`.
- No debe sustituir a `qopa-verify` como dueño de la trazabilidad consolidada.
- No debe reconstruir una traza parcial que haga “desaparecer” historias de otros changes.

Reglas de sincronización
- `tasks.json` y `tests.json` son la fuente operativa de estado.
- `tasks.md` y `tests.md` son opcionales y, si existen, deben tratarse como vistas derivadas o apoyo humano.
- No inventar IDs inexistentes.
- No marcar una tarea en `done` si la evidencia real no lo respalda.
- No marcar una prueba en `passing` si no existe validación suficiente.
- Si la implementación ya terminó y todas las pruebas del change están en `passing`, el change puede quedar en `ready`.

Consumo de `QOPA_REPORT_JSON`
- Si existe un bloque `QOPA_REPORT_JSON`, usarlo como fuente prioritaria para:
  - actualizar `tasks.json`
  - actualizar `tests.json`
  - registrar `execution-report.json`
  - anexar `progress.md`
- Si el reporte menciona IDs desconocidos:
  - no inventarlos
  - registrar el problema en `progress.md` o en notas locales

Trazabilidad en sync
- `project-spec.json.traceability` en este paso es un resumen operativo, no la confirmación final.
- Ese resumen debe construirse con visión global del proyecto:
  - historias del proyecto
  - tasks y tests de todos los changes
  - con foco visual en el `active_change_id`, pero sin perder el resto
- `code_ref_count` y `doc_ref_count` pueden conservar el último valor conocido si no hay verificación nueva.

Estados válidos
- Task:
  - `todo`
  - `in-progress`
  - `done`
  - `blocked`
- Test:
  - `pending`
  - `passing`
  - `failing`

Sincronización de historias de usuario
- El status de una historia se cambia en SU ARCHIVO (`.devspace/stories/US-NNN/story.json`) — nunca en `project-spec.user_stories` (índice derivado que la extensión reconstruye).
- Si todas las tareas relevantes de una historia están `done` y sus pruebas relevantes están `passing`, la story puede pasar a `testing`.
- Si la implementación empezó pero no concluyó, usar `in-progress`.
- No cerrar historias solo por edición de documentos.

Estados sugeridos para stories
- `draft`: historia aún no aterrizada en tasks/tests.
- `todo`: historia lista pero no iniciada.
- `in-progress`: hay trabajo de implementación en curso.
- `testing`: implementación hecha y pruebas relevantes completadas o listas para verify.
- `done`: historia cerrada con evidencia suficiente y sin gaps relevantes abiertos.

Equivalencia con UI interna
- Este workflow debe comportarse como la reconciliación posterior a la ejecución del agente de implementación.
- Debe dejar el change listo para `qopa-verify` cuando la implementación ya esté completa.
