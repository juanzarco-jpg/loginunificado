---
description: Verifica calidad y trazabilidad del change activo con las mismas reglas lógicas de `qopa.verifyChange`, consolidando la vista global del proyecto.
---

Objetivo
- Confirmar si el change está consistente y listo para `verified`, o detectar errores y observaciones concretas.

Entradas mínimas
- `load-qopa-context`
- `change.json`
- `tasks.json`
- `tests.json`
- `project-spec.json`
- `.devspace/traceability/index.json`
- código fuente y documentos relevantes del repo

Regla previa (híbrido)
- Antes de sellar: CORRER los tests referenciados en `tests.json` y actualizar sus status con honestidad (`passing`/`failing`/`pending`) según el output real. La validación de consistencia no sustituye la ejecución — un `passing` sin output que lo respalde es un error de proceso.

Reglas de validación
1. Cada `task.story_id` debe existir en `project-spec.user_stories`.
2. Cada `test.story_id` debe existir en `project-spec.user_stories`.
3. Si el change tiene `story_ids`, toda task y test del change debe pertenecer a ese scope.
4. `task.status` debe ser uno de:
   - `todo`
   - `in-progress`
   - `done`
   - `blocked`
5. `test.type` debe ser uno de:
   - `unit`
   - `integration`
   - `e2e`
   - `contract`
6. `test.status` debe ser uno de:
   - `pending`
   - `passing`
   - `failing`
7. Cada `task.test_refs[]` debe apuntar a `scenario_id` existente.
8. Cada story del scope debería tener al menos una task.
9. Cada story del scope debería tener al menos una prueba.
10. Debe buscarse evidencia de referencias en código y documentos cuando aplique.

Persistencia esperada
- Actualizar `.devspace/traceability/index.json` con:
  - `active_change_id`
  - `generated_at`
  - `stories`
  - `tasks`
  - `tests`
  - `code_refs`
  - `doc_refs`
  - `errors`
  - `warnings`
- Actualizar `project-spec.json.traceability` con su resumen.
- Actualizar `change.json.status`:
  - `verified` si no hay errores
  - `in-progress` si hay errores

Regla clave de trazabilidad
- `.devspace/traceability/index.json` debe representar la trazabilidad consolidada del proyecto, no solo la del change activo.
- El `active_change_id` marca el change actualmente verificado, pero:
  - las historias del proyecto deben seguir visibles
  - tasks y tests de otros changes no deben desaparecer de la matriz global
- Si el agente reconstruye la traza, debe hacerlo agregando información de todos los changes disponibles.

Estructura esperada de `.devspace/traceability/index.json`
- `active_change_id`
- `generated_at`
- `stories[]` con:
  - `id`
  - `title`
  - `status`
  - `task_ids`
  - `test_ids`
  - `task_done_count`
  - `task_total`
  - `test_passing_count`
  - `test_total`
- `tasks[]` con:
  - `change_id`
  - `task_id`
  - `story_id`
  - `status`
  - `done`
  - `test_refs`
- `tests[]` con:
  - `change_id`
  - `scenario_id`
  - `story_id`
  - `type`
  - `status`
  - `checked`
- `code_refs[]` con:
  - `path`
  - `matches`
- `doc_refs[]` con:
  - `path`
  - `matches`
- `errors`
- `warnings`

Ownership de trazabilidad
- Este workflow es el dueño principal de la trazabilidad consolidada.
- `qopa-sync` puede preparar el estado, pero `qopa-verify` confirma consistencia entre:
  - stories
  - tasks
  - tests
  - code_refs
  - doc_refs

Severidad de hallazgos
- `FAILED` si hay errores de consistencia o scope.
- `OK con warnings` si no hay errores pero sí hallazgos relevantes.
- Observaciones menores como ausencia de `code_refs` pueden mantenerse como warning menor/informativo cuando el resto esté sano.

Criterio de salida
- `OK` si no hay errores ni warnings relevantes.
- `OK con warnings` si no hay errores pero sí warnings.
- `FAILED` si hay errores de consistencia o scope.

Equivalencia con UI interna
- Este workflow debe dejar el mismo resultado lógico que `qopa.verifyChange`.
