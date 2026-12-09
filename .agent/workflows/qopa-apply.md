---
description: Aplica los deltas del change activo a las specs base y sincroniza campos derivados de `project-spec.json`.
---

Objetivo
- Consolidar en la base del proyecto los cambios expresados en `specs/*` del change activo.

Entradas mínimas
- `load-qopa-context`
- `.devspace/specs/product/spec.md`
- `.devspace/specs/architecture/spec.md`
- `.devspace/specs/modules/spec.md`
- `.devspace/changes/<CHANGE_ID>/specs/product/spec.md`
- `.devspace/changes/<CHANGE_ID>/specs/architecture/spec.md`
- `.devspace/changes/<CHANGE_ID>/specs/modules/spec.md`
- `.devspace/project-spec.json`

Formato de delta esperado
- Secciones:
  - `## ADDED Requirements`
  - `## MODIFIED Requirements`
  - `## REMOVED Requirements`
- Entradas tipadas como:
  - `- functional: ...`
  - `- non_functional: ...`
  - `- open_question: ...`
  - `- module: ...`
  - `- risk: ...`
  - `- tech_stack: ...`
  - `- summary: ...`

Qué debe hacer
1. Integrar los deltas REDACTANDO las secciones afectadas de las specs base de forma coherente — reescribir la sección con el contenido consolidado, no acumular bullets sueltos al final. Conservar el historial útil.
2. Traducir deltas tipados a actualizaciones sobre `project-spec.json`:
   - `requirements` y `open_questions` (objetos con ID conforme a `.devspace/project-spec.schema.json`: los ítems que sobreviven conservan su id; los nuevos usan el siguiente secuencial)
   - `modules`
   - `risks`
   - `tech_stack_detected`
   - `summary`
3. Mantener `active_change_id`.
4. Actualizar `changes_index` y `last_updated`.

Reglas
- No usar `apply` para archivar ni verificar.
- Si el change no está `verified`, solo aplicar si la intención del usuario es explícita.
- Reescribir solo las secciones afectadas por los deltas; el resto de la spec base queda intacto.
- `apply` no sustituye a `sync` ni a `verify`: solo consolida deltas documentales/especificación.

Equivalencia con UI interna
- Este workflow debe dejar el mismo efecto persistente que `qopa.applyChange`.
