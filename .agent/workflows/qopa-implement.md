---
description: Ejecuta la implementación completa del change activo con estilo agentic tipo Antigravity, resolviendo tareas y pruebas hasta completar o bloquearse de verdad.
---

Objetivo
- Resolver el change activo de punta a punta dentro de su scope:
  - completar todas las tareas definidas
  - completar todas las pruebas definidas
  - corregir errores reales cuando aparezcan
  - dejar el estado SDD actualizado durante la ejecución

Modelo operativo esperado
- Este workflow NO debe actuar como un paso aislado con handoff inmediato.
- Debe comportarse como un agente de implementación continuo:
  1. identificar el siguiente item pendiente del change
  2. resolverlo usando el repo real como fuente de verdad
  3. actualizar estado estructurado
  4. continuar con el siguiente item
  5. detenerse solo cuando:
     - todas las tareas y pruebas estén completas
     - exista un bloqueo real no resoluble dentro del scope
     - el usuario pida detener la ejecución

Entradas mínimas
- `load-qopa-context`
- `change.json`
- `proposal.md`
- `design.md`
- `tasks.json`
- `tests.json`
- `plan.md`
- `progress.md`
- specs del change:
  - `specs/product/spec.md`
  - `specs/architecture/spec.md`
  - `specs/modules/spec.md`
- código fuente del repositorio

Fuente de verdad operativa
- `tasks.json` y `tests.json` son la fuente estructurada principal.
- `tasks.md` y `tests.md`, si existen, son vistas humanas o derivadas.
- El estado del repo real prevalece sobre narrativas o supuestos.

Reglas de ejecución
1. Trabajar solo dentro de `change.json.story_ids`.
2. No inventar historias fuera del spec.
3. Resolver una unidad de trabajo a la vez:
   - primero tasks pendientes
   - luego tests pendientes
4. No detenerse después de una sola tarea si el change aún tiene cola pendiente.
5. Si un item ya está satisfecho por evidencia real del repo, marcarlo y continuar.
6. Si una prueba falla, diagnosticar el error real, corregir dentro de scope y reintentar.
7. No marcar `done` o `passing` sin evidencia concreta:
   - archivos creados o editados
   - comando ejecutado con resultado satisfactorio
   - comportamiento verificable del repositorio
8. Si falta contexto crítico o existe bloqueo real, registrarlo explícitamente y detener solo ese punto.

Heurística tipo Antigravity
- El agente debe decidir por sí mismo si necesita:
  - inspeccionar archivos
  - editar código
  - crear o ajustar tests
  - ejecutar validaciones
  - corregir errores
- No forzar una herramienta específica por policy del workflow.
- Las herramientas deben estar disponibles durante toda la ejecución normal.
- El agente debe preferir resolver el problema real en el repo, no describir un plan teórico.

Secuencia esperada por cola
1. Leer `tasks.json` y `tests.json`.
2. Determinar el siguiente `TASK-*` no resuelto.
3. Implementarlo o confirmar por evidencia que ya quedó resuelto.
4. Persistir actualización en `tasks.json`.
5. Registrar avance en `progress.md`.
6. Repetir hasta que no queden tasks pendientes.
7. Tomar el siguiente `SCN-*` pendiente o fallando.
8. Implementar, ejecutar o reparar la prueba correspondiente.
9. Persistir actualización en `tests.json`.
10. Registrar evidencia y resultado en `progress.md`.
11. Repetir hasta completar toda la cola.

Persistencia mínima obligatoria durante la ejecución
- Actualizar `tasks.json` conforme avanza cada tarea:
  - `todo`
  - `in-progress`
  - `done`
  - `blocked`
- Actualizar `tests.json` conforme avanza cada prueba:
  - `pending`
  - `passing`
  - `failing`
- Anexar entradas de progreso en `progress.md` con:
  - timestamp
  - item trabajado
  - cambios relevantes
  - validación ejecutada
  - resultado

Evidencia recomendada
- Cuando sea posible, dejar evidencia de ejecución en:
  - `.devspace/changes/<CHANGE_ID>/runs/`
- Ejemplos válidos:
  - logs de ejecución
  - snapshots o diff summaries
  - reportes de prueba
  - archivos auxiliares de revisión o evidencia
- La evidencia no sustituye `tasks.json/tests.json`, pero sí complementa la auditoría del run.

Reglas de trazabilidad
- Toda tarea debe mapear a una `story_id` válida.
- Toda prueba debe mapear a una `story_id` válida.
- Reutilizar IDs `TASK-*` y `SCN-*` existentes cuando aplique.
- Si el agente descubre un gap real de implementación o validación:
  - puede proponer una nueva tarea o prueba
  - pero debe dejarlo explícito y consistente con la capa estructurada del change

Relación con errores y reintentos
- Un fallo de test o build no significa detener todo el workflow de inmediato.
- Si el error es corregible dentro del scope:
  - diagnosticar
  - aplicar fix
  - reintentar
- Solo detener el flujo cuando:
  - el error sea externo
  - falte una dependencia/permiso que el agente no pueda resolver
  - el cambio requerido esté fuera del scope del change

Límite de responsabilidad
- Este workflow no es dueño final de `verified`.
- Este workflow no reemplaza a `qopa-verify`.
- Pero sí debe dejar el change en el mejor estado posible para pasar a verificación:
  - tasks completas
  - pruebas ejecutadas
  - artifacts del change actualizados
  - evidencia del run disponible

Salida esperada
- Resumen humano breve del run.
- Lista de archivos modificados.
- Comandos de validación ejecutados y su resultado.
- Tareas y pruebas actualizadas.
- Bloque estructurado opcional para interoperar con otros workflows o runtimes.

Formato de reporte recomendado
- Resumen humano.
- Archivos cambiados.
- Validaciones ejecutadas.
- Estado final de tareas y pruebas.
- Bloque estructurado:

QOPA_REPORT_JSON_START
{
  "summary": "string",
  "test_run": {
    "command": "string",
    "total": 0,
    "passed": 0,
    "failed": 0,
    "skipped": 0,
    "notes": "string"
  },
  "tasks": [
    { "task_id": "TASK-001", "status": "todo|in-progress|done|blocked", "story_id": "US-001", "notes": "string" }
  ],
  "tests": [
    { "scenario_id": "SCN-001", "status": "pending|passing|failing", "story_id": "US-001", "type": "unit|integration|e2e|contract", "notes": "string" }
  ],
  "notes": ["string"]
}
QOPA_REPORT_JSON_END

Reglas finales
- No describir trabajo pendiente como si ya estuviera resuelto.
- No marcar un change como `verified` desde aquí.
- No detener el flujo solo porque una tarea terminó; continuar con la cola completa.
- No dejar el change a medio sincronizar:
  si hubo avance real, debe reflejarse en `tasks.json`, `tests.json` y `progress.md`.
- El objetivo de este workflow es parecerse al comportamiento autónomo del agente de implementación de DevSpace/Antigravity, no a un asistente de planeación por pasos.
