---
description: Crea, selecciona y administra changes de DevSpace con la misma estructura que usa la UI interna.
---

Objetivo
- Crear o actualizar changes de forma compatible con `qopa.proposeChange` y con el modelo SDD del proyecto.

Entradas mínimas
- `load-qopa-context`
- `.devspace/project-spec.json`
- `.devspace/changes/*`

Casos soportados
- Listar cambios existentes.
- Seleccionar o cambiar `active_change_id`.
- Crear un nuevo change.
- Refinar artifacts de un change existente.

Contrato de creación de change
- El ID debe seguir el formato `CHG-YYYYMMDD-###`.
- Debe existir al menos una `story_id` asociada.
- Se debe crear la estructura:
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

Contenido mínimo esperado
- `change.json`:
  - `id`
  - `title`
  - `status`
  - `created_at`
  - `updated_at`
  - `applied_at` cuando el change ya fue consolidado con `apply`
  - `summary`
  - `story_ids`
- `tasks.json`:
  - `version`
  - `items[]` con `task_id`, `story_id`, `status`, `acceptance_criteria_refs`, `test_refs`, `suggested_profile` (perfil DevSpace que la implementará, p.ej. `sdd-dev`) y opcionalmente `required_tools`/`required_mcp_servers`
- `tests.json`:
  - `version`
  - `items[]` con `scenario_id`, `story_id`, `type`, `expected_result`, `status`

Compatibilidad humana
- `tasks.md` y `tests.md` pueden generarse como vistas legibles, pero no deben tratarse como la fuente operativa del change.

Sincronización con project-spec
- Al crear o seleccionar un change:
  - actualizar `project-spec.json.active_change_id`
  - insertar o actualizar entrada en `changes_index`
  - pasar las historias del scope de `draft` a `todo` EN SUS ARCHIVOS (`.devspace/stories/US-NNN/story.json`) — el índice del spec se deriva de ahí
- Mantener `changes_index` como resumen corto, no como copia completa del change.

Reglas
- Toda ruta de archivo/directorio mencionada en `design.md`/`plan.md` debe ser REAL y verificada contra el repo — nunca inventar estructura (p.ej. escribir server/client cuando el repo usa backend/frontend).
- No crear un change sin historias válidas.
- No asociar una historia inexistente.
- No mover un change a `verified` o `archived` desde aquí salvo que sea una instrucción explícita y consistente con verificación previa.

Equivalencia con UI interna
- Este workflow debe producir el mismo estado persistente que `qopa.proposeChange` y la selección de change activo desde el panel.
