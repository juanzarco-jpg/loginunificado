# Layouts y mapeo (referencia)

Si el repo ya trae specs/assets de DevSpace, **copia su layout** (es la fuente). Este archivo es el fallback.

## Mapeo documento → artefacto

| Sección del requerimiento | Destino | Regla |
|---|---|---|
| Portada / versión / origen | `project.*`, `summary`, `sources` | `domain` = dominio de negocio en 2-4 palabras |
| Contexto, Objetivo | `specs/product` §1 Objetivo, §2 Éxito | Problema, quién se beneficia, valor |
| Alcance incluido | `requirements.functional` (RF-NNN) | 1 RF = 1 capacidad verificable, cita HU/RN |
| Fuera de alcance | `specs/product` "Explicitly Out of Scope" + guideline *Never* | Verbatim; es frontera, no tarea |
| Usuarios / actores | `specs/product` §1 + `story.actor` + roles en architecture | Un actor por fila |
| Stack impuesto | `specs/architecture` §2 + 1 `DEC-` por elección | `type: arquitectura`; fuente = sección del doc |
| Modelo de datos | `assets/esquema-datos.md` + `specs/architecture` §Datos | DDL **propuesto**, marcado como tal |
| Reglas de negocio `RN-xx` | `specs/product` §Reglas | Código y texto verbatim; NO duplicar como RF |
| Historias HU + escenarios | `stories/US-NNN/story.json` | Ver "Historias" |
| No funcionales | `requirements.non_functional` (RNF-NNN) | 1 línea del doc = 1 RNF |
| Criterios de entrega | `specs/product` §2 (métricas) + `tests` del change | Cuantificar lo cuantificable |
| Supuestos | `notes` (NOTE-NNN) | Verbatim |
| Contradicción / hueco / término sin definir | `open_questions` (OQ-NNN) | Nunca cerrar sin respuesta del usuario |
| Agrupación en changes (si el doc la declara) | `specs/modules` §Implementación + `decisions` | Solo documentar; crear changes es de `qopa-change` |

## Historias (`stories/US-NNN/story.json`, contrato `story.schema.json`)

- `id` = siguiente `US-` libre (nunca reutilizar). `title` = `"HUn — <título del doc>"`.
- `description` = "Como…, quiero…, para…" verbatim; `actor`; `status: "draft"`.
- `priority`: Alta→High, Media→Medium, Baja→Low, Crítica→Critical.
- `acceptance_criteria`: **un string por escenario**, `"Escenario n: título — Dado… Cuando… Entonces… Y…"` verbatim (no resumir, no fusionar, no reordenar).
- `linked_requirements`: RF/RNF que cubre. Las RN aplicables van en `notes` (`RN-01, RN-02…`) porque el schema solo admite RF/RNF.
- Contexto compartido de escenarios ("existe un préstamo…") → primera línea de `notes`.

## `project-spec.json` (editar solo estos campos)

`project`, `summary`, `requirements`, `suggested_requirements`, `open_questions`, `decisions`, `notes`, `agent_guidelines`, `risks`, `modules`, `tech_stack_detected`, `status`, `last_updated`.
No tocar: `user_stories`, `traceability`, `changes_index`, `active_change_id`, `discovery`.
IDs: `RF-` `RNF-` `SUG-` `OQ-` `DEC-` `NOTE-` `US-` secuenciales por prefijo, continuando los existentes.

## `specs/product/spec.md`

Estructura obligatoria según `especificacion-ia.md` (pilar 1):

1 Objetivo de negocio · 2 Criterios de éxito cuantitativos (números, sin adjetivos vagos) · 3 Alcance (In Scope / Explicitly Out of Scope) · 4 Identidad visual y Design System (solo si hay UI; tokens HEX, tipografía, grilla, guías; si el doc no la define → propuesta `[derivado]` + OQ) · 5 Reglas de negocio · 6 Casos de borde y gestión de errores · 7 Límites de autonomía del agente (Always / Ask first / Never).

**Sin sección de Historias de Usuario ni criterios de aceptación**: viven en `stories/US-NNN/story.json`; el spec las cita por código (HU / US) en una sola línea de cabecera.

## `specs/architecture/spec.md`

Estructura obligatoria según `especificacion-ia.md` (pilar 2): stack con **versiones exactas** (mayor.menor; si el doc no las da, proponer `[derivado]` + OQ), estructura y flujo de arranque, **las 6 áreas core** (Comandos, Pruebas, Estilo, Git, Boundaries, Esquema de datos) y Observabilidad.

1 Enfoque (monolito/otro + por qué) · 2 Stack con versiones exactas · 3 Estructura y capas (la regla pura de dominio aislada, si el doc la pide) · 4 Arranque · 5 Comandos (scripts con flags) · 6 Estrategia de pruebas (framework, ubicación, método por capa, cobertura numérica) · 7 Estilo de código (**extracto de código real representativo**, no descripción) · 8 Git (ramas, commits, requisitos de PR) · 9 Boundaries (qué no puede alterar el agente) · 10 Esquema de datos · 11 Observabilidad (endpoint de salud) · 12 Algoritmos y reglas clave · 13 Datos de referencia verbatim · 14 Decisiones · 15 Contrato de API · 16 Contenedores/despliegue · 17 Autenticación y autorización (o "No aplica" con la cita del doc).

## `specs/modules/spec.md`

Estructura obligatoria según `especificacion-ia.md` (pilar 3):

1 Catálogo con responsabilidad única (M0 Fundación primero) · 2 Separación de conceptos (UI vs lógica pura) · 3 Módulo 0 Fundación (tipado global, validaciones compartidas, conexiones centrales) · 4 Contratos de integración (firmas, tipos de entrada/salida) · 5 Detalle por módulo (responsabilidad, entradas/salidas, RN y HU que cubre) · 6 Estrategia de implementación secuencial (orden por fases; cada módulo depende solo de los anteriores).

## Assets → specs (enlazado)

La tabla es una **guía por nombre**; el agente decide el destino leyendo el contenido del asset. El inventario de `assets_vs_doc.py` es solo una sugerencia.

Cada asset existente se enlaza desde el spec y sección que le corresponde, con link markdown relativo desde `specs/<pilar>/spec.md`: `[esquema-datos.md](../../assets/esquema-datos.md)`. Formato de la línea:

`> Asset: [nombre.md](../../assets/nombre.md) — qué aporta. Precedencia: <el doc manda | el asset manda>.`

| Asset (por nombre) | Spec | Sección |
|---|---|---|
| esquema-datos, schema, modelo | architecture | Esquema de datos |
| git-plan, ramas, commits | architecture | Flujo de Git |
| convenciones, estilo-codigo, nomenclatura | architecture | Estilo de código |
| design-system, identidad, ux | product | Identidad visual y Design System |
| reglas-negocio, glosario, dominio | product | Reglas de negocio |
| modulos | modules | Catálogo de módulos |
| otro | architecture | Referencias (clasificar a mano y avisar) |

Reglas: el link va **bajo el encabezado** de la sección de su fila (o un sub-encabezado; `verify.py` revisa la jerarquía de encabezados). Un asset puede enlazarse en más de un spec si lo justifica, pero **siempre** en el de su fila. Si un asset contradice el doc, el link lleva la nota de conflicto con su `OQ-`. Un asset casi vacío se avisa, no se enlaza como si fuera fuente.

## `assets/`

`esquema-datos.md`, `convenciones.md`, `nomenclatura.md`, `estilo-codigo.md`, `git-plan.md`. Crear solo los que el doc justifique; el resto, OQ o nada.

## Gobernanza (`agent_guidelines` + product §7)

Siempre 3 listas — **Always** (leer assets antes de codear, citar `RN-xx`/`HU` en código y tests, parametrizar SQL), **Ask first** (cambiar el stack impuesto, agregar dependencias, tocar el esquema, ampliar alcance), **Never** (secretos en el repo, saltarse reglas de negocio, implementar lo "fuera de alcance", editar `traceability`/`changes_index` a mano). Añade las prohibiciones propias del doc (p. ej. "sin dependencias nuevas", "sin cadena de conexión en código").

## Riesgos

Derivados, no copiados: tecnología impuesta sin versión, conceptos citados pero no definidos (tokens, comandos), concurrencia, zona horaria de "hoy", alcance vs. tiempo declarado, choque con el repo existente. Una línea: `<riesgo> — <impacto> — <mitigación>`; marcar `[derivado]`.
