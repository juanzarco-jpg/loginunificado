---
description: Carga el contexto operativo completo de QOPA DevSpace antes de editar spec, changes, código o trazabilidad.
---

Objetivo
- Entender el estado real del proyecto, del spec y del change activo antes de actuar.

Cuándo usarlo
- Antes de usar cualquier workflow `qopa-*`.
- Siempre que el agente entre por primera vez al repo.
- Siempre que haya dudas sobre el `active_change_id`, el scope o el estado de trazabilidad.

Entradas mínimas
- `.devspace/project-spec.json`
- `.devspace/project-spec.schema.json` (contrato del spec — las escrituras se validan contra él)
- `.devspace/story.schema.json` (contrato de las historias)
- `.devspace/stories/*/story.json` para las historias relevantes (el spec solo trae el índice resumido)
- `.devspace/specs/product/spec.md`
- `.devspace/specs/architecture/spec.md`
- `.devspace/specs/modules/spec.md`
- `.devspace/traceability/index.json` si existe
- `.devspace/assets/*` si existen documentos de contexto
- `.devspace/changes/*` para listar cambios disponibles

Lectura obligatoria
1. Leer `project-spec.json` y extraer:
   - `project`
   - `summary`
   - `status`
   - `requirements`
   - `suggested_requirements`
   - `open_questions`
   - `user_stories`
   - `active_change_id`
   - `changes_index`
   - `traceability`
2. Identificar el `active_change_id`.
3. Si existe change activo, leer:
   - `change.json`
   - `proposal.md`
   - `design.md`
   - `tasks.json`
   - `tests.json`
   - `plan.md`
   - `progress.md`
   - `specs/product/spec.md`
   - `specs/architecture/spec.md`
   - `specs/modules/spec.md`
4. Si hay assets, leer primero los más relevantes por nombre o por la intención actual.

Contrato de trazabilidad a cargar
- `project-spec.json.traceability` es un resumen de UI.
- `.devspace/traceability/index.json` es la persistencia detallada.
- Al interpretar trazabilidad:
  - usar `tasks[].task_id`, no `id`
  - usar `tests[].scenario_id`, no `id`
  - usar `stories[].task_ids` y `stories[].test_ids` para agregados por historia

Contrato interno de DevSpace
- `project-spec.json` es el resumen y estado de panel.
- `project-spec.user_stories` es un ÍNDICE DERIVADO: la extensión lo reconstruye desde `.devspace/stories/US-NNN/story.json` — editarlo directamente se pierde. El estado/contenido de una historia SIEMPRE se cambia en su archivo.
- `.devspace/state/` es interno de la extensión (sesiones de chat, índice de código): no leerlo como contexto ni editarlo.
- El detalle SDD vive en `.devspace/changes/<CHANGE_ID>/`.
- `tasks.json` y `tests.json` son la fuente estructurada de verdad.
- `tasks.md` y `tests.md`, si existen, son vistas generadas o apoyo humano, no la fuente operativa.
- `verifyChange` valida story -> task -> test -> code/doc.
- `applyChange` fusiona deltas del change a `.devspace/specs/*` y sincroniza campos derivados en `project-spec.json`.
- `archiveChange` solo debe ocurrir cuando el change está listo o se fuerce conscientemente.

Checklist de contexto
1. Confirmar si el objetivo actual es:
   - mantener spec
   - proponer change
   - implementar
   - sincronizar avance
   - verificar
   - aplicar
   - archivar
2. Confirmar historias en scope del change activo.
3. Confirmar IDs existentes de tareas y pruebas.
4. Confirmar warnings/errores de trazabilidad actuales.
5. Confirmar si hay documentos en `assets` que deban gobernar el cambio.

Reglas
- No modificar archivos en este paso salvo que el usuario lo pida explícitamente.
- Si falta contexto crítico, reportarlo antes de actuar.
- No asumir que el último change de la carpeta es el activo: usar `project-spec.json`.
- No asumir que las vistas markdown existan o estén actualizadas: usar `tasks.json/tests.json` como referencia principal.

Salida esperada
- Resumen breve del estado del proyecto.
- Change activo y `story_ids` en scope.
- Riesgos o gaps detectados.
- Recomendación del siguiente workflow `qopa-*`.
