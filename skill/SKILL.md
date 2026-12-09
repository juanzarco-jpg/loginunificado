---
name: generating-devspace-context
description: Use when a requirement document (.docx, .md, .pdf, Word "requerimiento") must become DevSpace project context - project-spec, user stories, product/architecture/modules specs, risks, agent guidelines - before any change or code exists. Triggers - "genera el contexto de devspace", "lee el requerimiento", "specs iniciales", "historias de usuario del documento".
---

# Generating DevSpace context

## Overview
Requerimiento → contexto DevSpace trazable. Orden fijo: **analizar → planear → crear → verificar**. Lo que no está en el documento se marca `[derivado]` o va a `open_questions`; nunca se inventa ni se cierra una pregunta por el usuario.

Los scripts viven en `scripts/` junto a este archivo; se invocan con `python`.

## Pasos

**0. Preflight**
- Ubicar el documento (argumento, o preguntar). `.docx` → `python scripts/docx_to_md.py <doc> <scratch>/req.md` (`.doc` legacy: pedir `.docx`). `.md/.txt` se leen directo.
- Leer `.devspace/project-spec.schema.json` y `story.schema.json` si existen: son el contrato.
- **Clasificar el workspace** comparando `project.name` y el título del doc con lo existente:

| Situación | Acción |
|---|---|
| Vacío (sin requirements, stories ni specs) | Continuar |
| **Mismo proyecto**, specs/spec-json desactualizados o vaciados a propósito | No parar por el proyecto; preguntar **solo** cómo tratar specs: *solo el doc* / *ampliar con lo existente* |
| **Otro proyecto** (nombre o dominio distinto) | PARAR: workspace nuevo / ampliar / reemplazar |
| Dudoso | Tratar como "otro proyecto" y preguntar |

- Siempre: `assets/*` no se modifican sin pedirlo; stories e historial existentes (p. ej. `US-030`, changes archivados) se conservan y los ids nuevos continúan la secuencia.

**1. Analizar** (sin escribir). Leer el markdown completo y entregar al usuario:
- Tabla de cobertura: cada sección del doc → artefacto destino (`references/layouts.md`, "Mapeo").
- Inventario con conteos: actores, RN, HU y escenarios por HU, RNF, entidades, stack impuesto, supuestos.
- **Assets** (si existe `.devspace/assets/`): `python scripts/assets_vs_doc.py .devspace/assets <req.md>` imprime (a) inventario con el spec y sección destino de cada asset y (b) conflictos assets↔doc. Cada asset debe leerse (¿vacío? ¿desactualizado?) antes de enlazarlo. Cada conflicto es candidato a `OQ-`; confirmar leyendo ambos textos antes de registrar. También comparar a mano títulos de stories existentes contra los códigos HU del doc (choques de nombre).
- Hallazgos: contradicciones, términos sin definir, huecos → candidatos a `OQ-`.

**2. Planear.** Lista de archivos a crear/editar con rangos de ID (RF-, RNF-, US-, DEC-, OQ-, NOTE- desde el siguiente libre). Si el preflight pidió confirmación, esperarla; si el workspace está vacío, continuar.

**3. Crear**, en este orden (cada paso se apoya en el anterior):
1. `assets/*` que el doc justifique (solo si no existen; si existen, ver preflight).
2. `project-spec.json` (solo campos permitidos en `references/layouts.md`): RF/RNF, decisions, notes, open_questions, risks, modules, agent_guidelines, summary.
3. `stories/US-NNN/story.json`, una por HU, escenarios verbatim: copiar cada "Escenario n:" completo, sin resumir ni fusionar. Tú redactas las stories; `verify.py` comprueba después que sean 1:1 con el doc.
4. `specs/product`, `specs/architecture`, `specs/modules`, siguiendo los 3 pilares de `references/especificacion-ia.md` (elementos mandatorios) y las secciones de `references/layouts.md`. **Product no lleva sección de Historias de Usuario**: viven en `stories/`. Si los specs traen la plantilla por defecto de DevSpace (secciones "(pendiente)": Visión y contexto, Experiencia y flujos clave…), reemplazarla por completo, no rellenarla. Si el doc no aporta un elemento mandatorio (versiones exactas, design system, comandos), proponerlo `[derivado]` + `OQ-`; no omitir la sección.
5. **Enlazar los assets** existentes en el spec y sección correctos (tabla "Assets → specs" de `references/layouts.md` es una guía; **decides tú leyendo el contenido de cada asset**, no solo su nombre), con link markdown relativo `[nombre.md](../../assets/nombre.md)` **bajo el encabezado de esa sección** (o un sub-encabezado suyo), más una línea de qué aporta y su precedencia. (Con los specs ya escritos.) Un asset no enlazado queda huérfano para el agente.
6. Fin: indicar `qopa-change` para crear los changes (respetar la agrupación que declare el doc) y `qopa-sync`/`qopa-verify` después. No crear changes ni tocar `traceability`.

**4. Verificar** (con evidencia, antes de decir "listo")
- `python scripts/verify.py .devspace <req.md>`. Debe terminar con 0 FAIL: schema, ids únicos, RN en product y en HU, escenarios 1:1 y verbatim, referencias resueltas, decisiones citan el doc, secciones mandatorias de los 3 pilares y **ausencia** de historias en product.
- Si `jsonschema` no está instalado el schema queda sin validar: decirlo, no darlo por bueno.
- El script no juzga semántica: revisar a mano que cada `linked_requirements` apunte al RF/RNF correcto (un id existente pero equivocado pasa el chequeo).
- Reportar WARN y diferencias de conteo, no esconderlas.

## Reglas
- Verbatim para RN, escenarios, datos de referencia, valores impuestos (stack, nombres, mensajes).
- La gobernanza (Always / Ask first / Never) sale del doc + `references/layouts.md`; incluir las prohibiciones propias del documento.
- Idioma de los artefactos = idioma del documento.

## Errores comunes
| Error | Corrección |
|---|---|
| Resumir escenarios o fusionar HU | Un string por escenario, verbatim |
| Duplicar RN como RF | RF cita la RN; el texto vive solo en product §Reglas |
| Presentar DDL/estructura propuesta como requisito | Marcar "propuesto"; solo el stack/valores del doc son impuestos |
| Resolver una ambigüedad por criterio propio | `open_questions`, y seguir con el supuesto más conservador anotado |
| Editar `user_stories`, `changes_index`, `traceability` | Se sincronizan solos (`qopa-sync`) |
| Enlazar una story al RNF equivocado (id existente) | Revisión manual de `linked_requirements`; verify.py solo detecta ids inexistentes |
| Parar por "contenido previo" cuando es el mismo proyecto | Usar la tabla del preflight; preguntar solo por specs |
| Copiar HU y escenarios dentro de `specs/product` | Solo citar por código; el contenido vive en `stories/` |
| Omitir una sección mandatoria porque el doc no la trae | Proponerla `[derivado]` + OQ (ver checklist en `especificacion-ia.md`) |
