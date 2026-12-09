---
description: Mantiene y evoluciona `project-spec.json` a partir de conversación, repo y assets del proyecto.
---

Objetivo
- Crear o refinar la especificación del proyecto sin romper el contrato del spec.

Entradas mínimas
- `load-qopa-context`
- `.devspace/project-spec.json`
- `.devspace/project-spec.schema.json`
- `.devspace/assets/*` cuando haya contexto documental
- `discovery/*` y `traceability/index.json` cuando aporten evidencia

El contrato
- Los SHAPES de `project-spec.json` los define `.devspace/project-spec.schema.json` — leerlo ANTES de editar; cada escritura se valida contra él.
- Las historias completas viven en `.devspace/stories/US-NNN/story.json`, cuyo contrato es `.devspace/story.schema.json`. En el spec solo queda `user_stories` como ÍNDICE DERIVADO (se sincroniza solo — NO editarlo).
- Regla de IDs (aplica a RF-/RNF-/SUG-/OQ-/DEC-/NOTE-/US-): secuenciales por prefijo; conservar los existentes, asignar el siguiente a ítems nuevos, nunca reutilizar un id borrado. La secuencia SUG- es global entre functional y non_functional.

Campos que sí puede modificar (en project-spec.json)
- `project.*`, `summary`
- `requirements.*` y `suggested_requirements.*` (sugeridos NO se auto-aceptan: al promover, quitar de suggested y agregar a requirements con id RF-/RNF- nuevo)
- `open_questions` (se cierran SOLO con respuesta del usuario: eliminar la pregunta y registrar la resolución en `decisions`)
- `decisions`, `notes`, `agent_guidelines`
- `status` cuando tenga sentido operativo

Historias (fuera del spec)
- Crear/refinar: escribir `.devspace/stories/US-NNN/story.json` (siguiente correlativo) conforme a su schema; adjuntos en `.devspace/stories/US-NNN/attachments/`.
- Cambiar status de una historia: editar su archivo (el índice del spec se sincroniza solo).

Campos que no debe manipular libremente
- `last_updated` fuera de una edición real
- `user_stories` (índice derivado)
- `traceability` salvo que el objetivo explícito sea sincronización técnica y exista evidencia suficiente
- `active_change_id` y `changes_index` salvo que el objetivo sea selección/creación de change

Uso de assets
- Si existen documentos en `.devspace/assets`, tratarlos como fuente primaria de negocio o requisitos.
- Priorizar assets relevantes por nombre o por la intención del usuario.
- Si un asset contradice el spec actual, no sobrescribir a ciegas:
  registrar una `open_question` o una `decision` con contexto.

Equivalencia con comportamiento interno
- Este workflow debe comportarse como el triage/spec manager de DevSpace.
- Puede responder preguntas del usuario, pero si descubre nuevo conocimiento relevante debe dejarlo persistido en el spec.

Relación con trazabilidad y ejecución
- No usar `qopa-spec` para sincronizar resultados técnicos de implementación o pruebas.
- Si el cambio vino de ejecución real, usar primero `qopa-sync` y luego `qopa-verify`.
- `qopa-spec` puede reflejar resultados verificados en requisitos, decisiones o notas, pero no reemplaza esos workflows.

Salida esperada
- Respuesta breve al usuario.
- Cambios persistidos al spec de forma consistente y mínima.
- Si falta contexto, una o más `open_questions`.
