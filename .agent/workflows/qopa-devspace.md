---
description: Workflow maestro para operar QOPA DevSpace desde un agente IDE, alineado al ciclo actual de implementación continua y cierre SDD.
---

Objetivo
- Elegir el workflow correcto de DevSpace y ejecutar el ciclo operativo completo respetando el contrato interno del proyecto.

Secuencia base
1. Ejecutar `load-qopa-context`.
2. Clasificar la intención del usuario.
3. Enrutar al workflow específico correcto.
4. Realizar cambios mínimos, consistentes y persistidos.
5. Si se tocó un change activo, cerrar el ciclo SDD correcto:
   - `qopa-implement` resuelve el change completo dentro de su scope
   - `qopa-sync` reconcilia artifacts y resumen operativo cuando haga falta
   - `qopa-verify` consolida trazabilidad global y decide `verified`
   - `qopa-apply` consolida deltas hacia specs base
   - `qopa-archive` cierra el change

Enrutamiento sugerido
- Si el usuario quiere crear o refinar la especificación:
  usar `qopa-spec`.
- Si el usuario quiere crear, listar o seleccionar changes:
  usar `qopa-change`.
- Si el usuario quiere implementar un change activo:
  usar `qopa-implement`.
- Si el usuario quiere reconciliar o reparar el estado SDD del change:
  usar `qopa-sync`.
- Si el usuario quiere validar consistencia, readiness o trazabilidad:
  usar `qopa-verify`.
- Si el usuario quiere consolidar deltas del change hacia specs base:
  usar `qopa-apply`.
- Si el usuario quiere cerrar un change:
  usar `qopa-archive`.
- Si el usuario quiere actualizar documentación:
  usar `qopa-docs`.

Reglas globales
- Tratar `project-spec.json` como resumen operativo del proyecto.
- Tratar `.devspace/changes/<CHANGE_ID>/` como fuente detallada del change.
- Respetar `active_change_id` y `story_ids`.
- No inventar IDs de historias fuera del spec.
- Reutilizar `TASK-*` y `SCN-*` existentes cuando se reporte avance.
- Mantener trazabilidad explícita entre historia, tarea, prueba y evidencia.

Flujo esperado del change activo
- `qopa-implement` no debe quedarse en una sola tarea aislada:
  debe continuar hasta terminar tasks y luego tests, o detenerse por bloqueo real.
- `qopa-sync` no es un paso obligatorio después de cada pequeña edición:
  se usa cuando se necesite reconciliar artifacts, reparar estado o actualizar resumen operativo.
- `qopa-verify` es el paso natural después de que implementación y pruebas del change quedaron completas.
- `qopa-apply` solo debe ejecutarse cuando el change ya está listo para consolidar specs.
- `qopa-archive` solo debe ejecutarse cuando el change esté efectivamente listo para cierre histórico.

Responsabilidad por estado
- `qopa-implement`:
  ejecuta tasks y tests del change, actualiza `tasks.json/tests.json/progress.md` y deja evidencia del run.
- `qopa-sync`:
  reconcilia artifacts del change y actualiza el resumen operativo sin sustituir a `verify`.
- `qopa-verify`:
  es dueño de `.devspace/traceability/index.json`, de `project-spec.traceability` y del cambio a `verified`.
- `qopa-apply`:
  es dueño de la consolidación de deltas hacia `.devspace/specs/*`, `project-spec.json` y `applied_at`.
- `qopa-archive`:
  es dueño del cierre histórico del change y del changelog.

Trazabilidad
- La trazabilidad visible del proyecto debe tratarse como global, no solo del change activo.
- `traceability/index.json` debe poder reflejar historias, tasks y tests de todos los changes existentes.
- El `active_change_id` indica el foco actual de operación, no un filtro exclusivo de toda la matriz del proyecto.

Equivalencia con UI interna
- El runtime interno de DevSpace consolidó estas operaciones en la tool `sdd` (actions: load_context, refresh_discovery, create_change, verify_change, apply_change, archive_change) que corre en los chats del panel Vibe. Estos workflows replican la MISMA semántica y los MISMOS archivos por convención:
- `qopa-spec` equivale al triage/spec management (chat de triage).
- `qopa-change` equivale a `sdd` action `create_change`.
- `qopa-implement` equivale al agente de implementación continuo (chat del change).
- `qopa-sync` equivale a la reconciliación operativa del change.
- `qopa-verify` equivale a `sdd` action `verify_change` (+ correr los tests reales antes).
- `qopa-apply` equivale a `sdd` action `apply_change` (+ redactar las specs globales).
- `qopa-archive` equivale a `sdd` action `archive_change` (+ historias a done en sus archivos).
