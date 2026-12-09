# Especificación para Agentes de IA (referencia)

Fuente: `docs/Especificacion.pdf` (3 págs.). Una especificación optimizada para IA se divide en **tres pilares independientes** (Producto, Arquitectura, Módulos) para alimentar al agente solo con la sección relevante a su tarea.

> **Decisión del proyecto:** el pilar Producto **no incluye** la sección "Historias de Usuario y Criterios de Aceptación". Las historias viven en `.devspace/stories/US-NNN/story.json` y el spec las cita por código (HU / US). No duplicarlas.

## 1. Especificación de Producto — el "Qué" y el "Por qué"

PRD profesional y fuente única de verdad del comportamiento del negocio. Elementos mandatorios:

| # | Elemento | Qué exige |
|---|---|---|
| 1.1 | **Objetivo de negocio (User Value)** | Problema que resuelve, a quién beneficia y por qué es valiosa. Evita decisiones de diseño que desvíen el propósito comercial. |
| 1.2 | **Criterios de éxito cuantitativos** | Métricas numéricas y medibles (ej. "respuesta < X ms", "cobertura funcional específica"). Prohibidos adjetivos vagos: "rápido", "intuitivo". |
| 1.3 | **Alcance delimitado** | *In Scope*: funcionalidades exactas. *Explicitly Out of Scope (DO NOTs)*: restricciones negativas críticas; decir qué no hacer evita gastar tokens en código innecesario. |
| 1.4 | **Identidad visual y Design System** *(condicional: solo si hay UI)* | Color tokens exactos (HEX/RGB/RGBA: primario, fondo, acentos, superficies) · Tipografía (nombre y pesos para títulos, subtítulos, cuerpo) · Grilla y espaciado (unidad base, ej. 8 px, márgenes) · Guías estéticas (blur, esquinas, estados hover/clic). |
| 1.5 | ~~Historias de usuario y criterios de aceptación~~ | **Excluido en este proyecto** (viven en `stories/`). |
| 1.6 | **Casos de borde y gestión de errores** | Fallos, pérdida de conectividad, entradas anómalas. Si no se especifican, la IA solo programa el *happy path*. |
| 1.7 | **Límites de autonomía (Agent Boundaries)** | Tres niveles estrictos: **Always** (tareas automáticas obligatorias, ej. linters/tests) · **Ask first** (requieren confirmación humana, ej. cambiar esquema de BD o despliegue) · **Never** (prohibiciones absolutas, ej. subir secretos). |

## 2. Especificación de Arquitectura — las "Reglas del juego de ingeniería"

Traduce los requerimientos de producto en restricciones técnicas, configuración e infraestructura. Elementos mandatorios:

| # | Elemento | Qué exige |
|---|---|---|
| 2.1 | **Tech stack con versiones exactas** | Lenguajes, frameworks y librerías con versión mayor y menor. Sin versión la IA usa sintaxis obsoleta o genera incompatibilidades. |
| 2.2 | **Estructura del proyecto y flujo de arranque** | Mapa jerárquico de capas con propósito y responsabilidad de cada dominio; cómo se inicializa el sistema y con qué dependencias de entorno. |
| 2.3 | **6 áreas core (mandatarias por AX)** | Ver tabla siguiente. |
| 2.4 | **Observabilidad básica** | Monitoreo mínimo de salud de servicios (ej. endpoint de estado). |

Las 6 áreas core:

| Área | Contenido exigido |
|---|---|
| 1. **Comandos** | Lista exacta de scripts reales con sus flags (desarrollo, build de producción…). La IA los consulta continuamente. |
| 2. **Estrategia de pruebas** | Frameworks, ubicación lógica de las pruebas, metodología por capa, expectativas numéricas de cobertura. |
| 3. **Estilo de código** | **Extracto de código real representativo** como plantilla de convenciones sintácticas, tipado y manejo de errores — no descripción conceptual. |
| 4. **Flujo de Git** | Nombrado de ramas, convención de mensajes de commit, requisitos de integración en revisión de código. |
| 5. **Límites y fronteras operativas** | Qué puede o no alterar la IA: datos destructivos, secretos, configuraciones excluidas. |
| 6. **Esquema de datos** | Estrategia de persistencia, modelos, relaciones y configuración de almacenamiento. |

## 3. Especificación de Módulos — "Divide y vencerás"

Atomiza el sistema en bloques lógicos independientes y secuenciales para procesar micro-tareas aisladas y evitar saturar el contexto. Elementos mandatorios:

| # | Elemento | Qué exige |
|---|---|---|
| 3.1 | **Módulo 0 (Fundación)** | Bloque base obligatorio: tipado global, validaciones compartidas y conexiones centrales, **antes** de la lógica de negocio. |
| 3.2 | **Catálogo con responsabilidad única** | Cada componente con frontera bien delimitada de responsabilidades técnicas y comerciales. |
| 3.3 | **Separación de conceptos (SoC)** | Diferenciar módulos de interfaz (capa visual, estados de presentación) de los de lógica pura (entidades, casos de uso, dominio). |
| 3.4 | **Contratos de integración e interfaces** | Firmas lógicas, tipos de entrada/salida y modelos de intercambio entre módulos. |
| 3.5 | **Estrategia de implementación secuencial** | Mapa de ruta por fases cronológicas: qué módulo primero y prerrequisitos de los siguientes. |

## Checklist de completitud (usado por `scripts/verify.py`)

- Producto: 1.1, 1.2, 1.3 (In **y** Out), 1.6, 1.7 (Always / Ask first / Never); 1.4 solo si hay UI; **sin** 1.5.
- Arquitectura: 2.1, 2.2, las 6 áreas, 2.4.
- Módulos: 3.1–3.5.
- Lo que el requerimiento no aporta (versiones exactas, design system, comandos) se **propone marcado `[derivado]`** y se registra un `OQ-` para confirmarlo; no se omite la sección.
