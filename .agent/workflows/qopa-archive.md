---
description: Cierra y archiva el change activo conservando evidencia y actualizando el resumen del proyecto.
---

Objetivo
- Mover un change a estado archivado sin perder trazabilidad ni contexto histórico.

Entradas mínimas
- `load-qopa-context`
- `change.json`
- `proposal.md`
- `.devspace/project-spec.json`
- `.devspace/traceability/index.json`
- `.devspace/docs/changelog.md` si existe

Precondiciones recomendadas
- El change debería estar en `verified`.
- La trazabilidad del change debería estar actualizada y sin errores críticos.

Qué debe hacer
1. Validar el estado actual del change.
2. Confirmar si la trazabilidad corresponde al `active_change_id`.
3. Marcar `change.json.status = archived`.
4. Redactar la entrada del changelog (3-5 líneas HONESTAS de lo que realmente se implementó, con base en `progress.md` y `tasks.json` — no copiar la propuesta) y agregarla a `.devspace/docs/changelog.md`.
5. Pasar las historias del scope a `done` EN SUS ARCHIVOS (`.devspace/stories/US-NNN/story.json`) — el índice del spec se deriva de ahí.
6. Actualizar `project-spec.json.changes_index`.
7. Limpiar `project-spec.json.active_change_id` si el change archivado era el activo.

Reglas
- No archivar silenciosamente un change con errores de verificación.
- Si se archiva con inconsistencias, dejarlo explícito en el changelog o en una nota.
- No borrar evidencia, logs, tasks, tests ni progress del change.

Equivalencia con UI interna
- Este workflow debe producir el mismo estado final que `qopa.archiveChange`.
