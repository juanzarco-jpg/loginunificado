# Product Spec — Monex Login Centralizado Único (Fase 1)

Fuente: `assets/Propuesta Monex Login Centralizado - Version Equipo (1).pdf` (Qualtop, "Monex - Login Centralizado Único", 18 págs.). Contrato de ids, decisiones, notas, preguntas y riesgos: `.devspace/project-spec.json`.

Actores del sistema: **colaborador interno** (autenticado por Entra ID), **cliente externo** (banca de personas y empresas, autenticado por WSO2), **operador de Monex** (administrador del catálogo de aplicativos, con roles/claims de Entra ID), **aplicativo cliente** (sistema consumidor de la fachada `auth`), **equipo de seguridad de Monex** (consumo del registro de auditoría).

> Este spec describe el **qué** y el **por qué**. Las historias de usuario y sus escenarios no se duplican aquí: viven en `.devspace/stories/US-NNN/story.json` y el documento fuente no contiene historias con formato «Escenario n:» (ver NOTE-008). El desglose funcional vive en la matriz RF/RNF de `project-spec.json` y en §8 del documento (criterios de aceptación por entregable).

## 1. Objetivo de negocio (User Value)

Monex enfrenta una problemática operativa, de ciberseguridad y de arquitectura en su infraestructura de identidad y autenticación de usuarios:

- Como medida de protección perimetral, la plataforma WSO2 dejó de estar expuesta directamente hacia internet. Esta acción de seguridad deshabilitó o dejó inoperativas múltiples aplicaciones críticas de negocio cuya capa de frontend en internet realizaba solicitudes de autenticación consumiendo de forma directa los servicios de WSO2.
- La plataforma WSO2 asumió históricamente funciones de autenticación sobre aplicaciones y microservicios de uso estrictamente interno. Esta asignación inadecuada ocasionó una duplicación del directorio activo institucional, incrementó la complejidad en la administración de cuentas y bloqueó la implementación de un segundo factor de autenticación (MFA) homologado para colaboradores internos, dado que Microsoft Entra ID proporciona MFA nativo y activable de forma centralizada.
- Forzar a cada equipo de desarrollo a integrar Microsoft Entra ID o WSO2 de manera independiente generaría divergencias técnicas, configuraciones heterogéneas y un alto costo de mantenimiento ante futuros cambios técnicos.

**Valor de la solución (Fase 1):** un módulo centralizador de autenticación denominado **Authenticator**, desplegado sobre la plataforma Azure Red Hat OpenShift (ARO), que actúa como motor de Single Sign-On (SSO) y gestiona de forma centralizada las peticiones de autenticación hacia Microsoft Entra ID (colaboradores internos, con MFA nativo y redirección directa a la pantalla de Microsoft) o hacia WSO2 (clientes externos, banca de personas y empresas) a través del enlace privado Axtel.

Beneficios por actor:

| Actor | Beneficio concreto |
|---|---|
| Colaborador interno | MFA homologado y activable de forma centralizada por Entra ID, sin pantallas propias que mantener; una sola identidad institucional. |
| Cliente externo | Autenticación hacia WSO2 sin exponer WSO2 ni el clúster central a internet; microfront de login listo para desplegar localmente en cada aplicativo. |
| Operador de Monex | Catálogo centralizado de aplicativos (una sola matriz `application_id` → llaves, secretos, URIs, canal), sin credenciales dispersas en frontends ni configuraciones locales. |
| Equipo de desarrollo de aplicativos | Una interfaz y librería unificadas (`auth-consumer`) que oculta Entra ID/WSO2 y sus protocolos; se elimina la integración ad hoc por equipo. |
| Seguridad de Monex | Registro centralizado de eventos y transacciones de seguridad para auditoría y trazabilidad de accesos. |

**Alcance del valor en Fase 1:** diseño e implementación del microservicio fachada con enrutamiento inteligente, mecanismos de transformación/intercambio/emisión de tokens normalizados, registro centralizado de auditoría, APIs internas estandarizadas, revisiones y escaneos de vulnerabilidades, pruebas funcionales E2E y de rendimiento, y acompañamiento en la puesta en producción.

## 2. Criterios de éxito cuantitativos

> Los umbrales numéricos provienen del documento (§4.5 RNF-006, §4.6, §8). Los marcados `[derivado]` son propuesta y requieren confirmación (OQ-002/OQ-003/OQ-006).

| # | Criterio | Meta | Fuente |
|---|---|---|---|
| CS-01 | Latencia propia de la fachada `auth` | < 150 ms (excluyendo latencia de IdPs externos) | RNF-006 (§4.5) |
| CS-02 | Latencia por salto hacia WSO2 por Axtel | ≤ 100 ms `[derivado]` | SUG-004 |
| CS-03 | Cobertura funcional de la matriz RF-001..RF-008 | 8/8 requisitos con prueba automatizada o de integración que lo cubra | §4.4 + §8 |
| CS-04 | Pruebas funcionales E2E | 100 % de los flujos E2E de §3.1 ejecutados para usuarios internos y externos | §4.2 (Actividades) + §3.1 etapa 4 |
| CS-05 | Pruebas de estrés y rendimiento | 100 % del plan de pruebas de estrés y rendimiento ejecutado sin hallazgos bloqueantes | §4.2 |
| CS-06 | Revisiones y escaneos de vulnerabilidades | Reporte de ejecución de revisiones, escaneos y remediación conforme a los estándares de seguridad de Monex | §4.2 + §4.3 (entregable 5) |
| CS-07 | Alta disponibilidad en PROD | Múltiples réplicas de pods y políticas de autorrecuperación activas | RNF-005 (§4.5) + §3.2 |
| CS-08 | Aislamiento de WSO2 | 0 rutas de WSO2 alcanzables desde internet; 100 % del tráfico con origen en el clúster ARO | RNF-002 |
| CS-09 | Exposición controlada | 100 % de las rutas expuestas del namespace `authenticator` autorizadas explícitamente en el WAF App Gateway | RNF-004 |
| CS-10 | Credenciales fuera del código | 0 secretos, llaves privadas o URIs sensibles en repositorio, bundles de front o logs | RNF-001 |
| CS-11 | Conectividad Axtel validada | Validación ARO–Axtel–WSO2 completada dentro de los primeros 3 días de Fase 1 | NOTE-002 (§5.1) |
| CS-12 | Retención del registro de auditoría | ≥ 12 meses `[derivado]` | SUG-003 (OQ-006) |
| CS-13 | Integración piloto | 4 namespaces piloto integrados (`banca`, `fx`, `trader`, `fx-admin`) | §3.1 etapa 3 + NOTE-006 |
| CS-14 | Duración del proyecto | 6 semanas de trabajo continuo (tabla de actividades: semanas 1–5 y 6–7) | §4.6 + NOTE-004 |
| CS-15 | Entregables completos | 5/5 entregables de §4.3 entregados | §4.3 + §8 |

## 3. Alcance delimitado

### 3.1 In Scope (Fase 1)

- **Microservicio Gestor (`auth`)**: fachada de entrada única que recibe las solicitudes de autenticación enviadas por los aplicativos; inspecciona la llamada y evalúa la regla configurada para el identificador de aplicación (`application_id`) registrado en su Base de Datos interna (RF-001).
- **Módulo de Identidad Interna (`entra-id-auth`)**: orquestación de la comunicación con Microsoft Entra ID en Azure, usando las pantallas nativas de inicio de sesión y captura del segundo factor (MFA) de Microsoft Entra ID; redirección directa del navegador del colaborador al portal oficial de Microsoft y retorno de un JWT firmado al aplicativo cliente (RF-002, RF-006).
- **Módulo de Identidad Externa (`wso2-auth`)**: gestión de la comunicación, protocolos (SAML 2.0, Client Credentials, PKCS12, OIDC) y conectividad hacia la plataforma WSO2 en el centro de datos local a través del enlace privado Axtel (RF-002, RF-007).
- **Base de Datos Interna de Aplicaciones**: almacenamiento centralizado de la matriz de aplicaciones autorizadas, asociando el `application_id` con sus respectivas llaves, secretos, URIs de retorno y canal de autenticación (Entra ID o WSO2) (RF-001, DEC-005).
- **Módulo de Administración UI (`auth-admin-ui`)**: pantalla/módulo gráfico dentro de Authenticator para que el equipo de operaciones registre y actualice los parámetros de las aplicaciones; acceso estrictamente protegido mediante validación de roles y claims de usuario en Microsoft Entra ID (RF-005, RF-008).
- **Componente consumidor (`auth-consumer`)**: librería cliente ligera y contenedor con Microfront de Login Desacoplado; además, consumo directo por APIs REST para aplicativos con pantalla propia (RF-008, DEC-006).
- **Mecanismos de transformación, intercambio y emisión de tokens normalizados** (RF-003, RF-004).
- **Registro centralizado de eventos y transacciones de seguridad** para auditoría y trazabilidad de accesos (RF-005).
- **Exposición de endpoints y APIs internas estandarizadas** para el consumo seguro por las aplicaciones cliente autorizadas (RF-001).
- **Revisiones, escaneos y remediación de vulnerabilidades** conforme a los estándares de seguridad de Monex (entregable 5, §4.3).
- **Pruebas funcionales E2E y de estrés y rendimiento**; **acompañamiento en la puesta en producción y transferencia de conocimiento** (§4.2).

### 3.2 Explicitly Out of Scope (DO NOTs — §4.7, verbatim)

- **Modificación o Mantenimiento Interno de WSO2**: No se incluye la reconfiguración interna, actualización de versión ni mantenimiento de la plataforma WSO2 on-premise.
- **Integración Directa con CyberArk en Fase Inicial**: El resguardo inicial se realizará exclusivamente en Secretos de OpenShift. La integración con CyberArk queda relegada a una etapa posterior.
- **Sincronización o Limpieza de Directorios Activos**: No se realizará tareas de migración, depuración ni unificación de cuentas de usuarios entre WSO2 y Entra ID.
- **Modificación de Código en Aplicaciones Legadas**: No se incluye el desarrollo ni la modificación interna de código sobre aplicaciones alojadas en Exalogic u OC3.
- **Habilitación de Infraestructura**: No se incluye la ejecución directa por parte de Qualtop de la habilitación de infraestructura, quedando supeditada al apoyo y realización por parte del equipo de Monex.
- **Despliegue en Ambientes (DEV, QA y PROD)**: No se incluye la ejecución de los despliegues en los diferentes ambientes por parte del equipo de Qualtop.
- **Administración Avanzada de Sesiones y Módulo Administrador**: No se incluye el desarrollo de funcionalidades de gestión avanzada de sesiones (SSO) ni de módulos de administración fuera del alcance definido.
- **Administración de Usuarios**: No se incluyen tareas de creación, baja, modificación o administración directa de perfiles de usuario dentro de los directorios institucionales.
- **Administración de Contraseñas**: No se incluye la gestión, restablecimiento o almacenamiento directo de contraseñas de usuarios en el módulo central.
- **Gestión de Grupos Corporativos**: No se incluye la creación ni la administración de grupos de usuarios en los directorios o proveedores de identidad.
- **Gestión de Roles Corporativos**: No se incluye la definición o administración de roles institucionales ajenos al control de acceso basado en roles (RBAC) especificado.
- **Gestión de Mecanismos MFA**: No se incluye la configuración interna, administración o desarrollo de políticas de segundo factor (MFA) ajenas a las provistas de forma nativa por Microsoft Entra ID.
- **Administración de Directorios de Identidad**: No se incluyen tareas de sincronización, migración, depuración ni mantenimiento de los directorios de identidad corporativos (Entra ID o WSO2).
- **Pantallas de Autenticación para Entra ID**: No se incluye el diseño o desarrollo de interfaces gráficas personalizadas para los flujos gestionados mediante redirección nativa en Microsoft Entra ID.
- **Formularios de Captura de Credenciales**: No se incluye el desarrollo de formularios de captura de credenciales fuera del componente estándar de microfront desacoplado o de las pantallas nativas de los proveedores.
- **Portales de Acceso para Usuarios Finales**: No se incluye la construcción de portales web o de acceso para usuarios finales ajenos a los componentes consumidores estándar.
- **Interfaces Gráficas de Administración Adicionales**: No se incluye el desarrollo de pantallas o interfaces de administración fuera del alcance definido.

> Nota de granularidad: la última viñeta de §4.7 aparece truncada en el documento fuente ("No se incluye el desarrollo de pantallas o interfaces de administración"); se interpreta como "fuera de `auth-admin-ui`", y el límite exacto entre la revalidación de sesión de `auth-consumer` y la "administración avanzada de sesiones" excluida se registra en OQ-007.

### 3.3 Roles del equipo (resumen operativo)

- **Qualtop — Backend Senior/SemiSenior**: microservicio fachada con enrutamiento y redirección inteligente, y configuración de mecanismos de intercambio y emisión de tokens.
- **Qualtop — Fullstack**: exposición y estandarización de APIs e interfaces para el consumo seguro por parte de las aplicaciones autorizadas.
- **Qualtop — Ingeniero de Pruebas**: revisiones, escaneos y remediación de vulnerabilidades conforme a los estándares de seguridad de Monex.
- **Monex — Líder de Proyecto**: coordinación general, validación de avances y gestión de prioridades de negocio.
- **Monex — Especialista de Redes y Seguridad**: autorización y supervisión de componentes integrados y lineamientos de seguridad institucional.
- **Monex — Administrador de Entra ID y WSO2**: suministro de accesos a repositorios y entornos.

## 4. Identidad visual y Design System

> **Derivado.** El documento fuente no define tokens de identidad visual, tipografía, grilla ni guías estéticas, aunque el proyecto tiene UI obligatoria (`auth-admin-ui` y el microfront de login de `auth-consumer`). La propuesta siguiente es `[derivado]` y queda pendiente de validación por Monex (OQ-005). Precedencia: el documento manda sobre esta propuesta; ante conflicto, prevalece el documento.

### 4.1 Tokens de color

| Token | HEX | Uso |
|---|---|---|
| `--color-brand-primary` | `#0F4C81` | Acciones primarias, botón de continuar, encabezado de `auth-admin-ui`. |
| `--color-brand-primary-hover` | `#0B3A63` | Estado hover/active de acciones primarias. |
| `--color-action` | `#1B6EC2` | Enlaces, foco de teclado, acciones secundarias. |
| `--color-feedback-error` | `#B3261E` | Credenciales inválidas, token expirado, aplicación no habilitada. |
| `--color-feedback-warning` | `#8A6100` | Avisos no bloqueantes (p. ej. reintento tras timeout del IdP). |
| `--color-feedback-success` | `#1E6B34` | Autenticación exitosa. |
| `--color-surface-base` | `#FFFFFF` | Fondo de pantallas y microfront. |
| `--color-surface-subtle` | `#F4F6F8` | Fondos de tablas y paneles secundarios de `auth-admin-ui`. |
| `--color-text-primary` | `#1A1A1A` | Texto principal. |
| `--color-text-secondary` | `#5A6570` | Texto de ayuda y etiquetas de tabla. |
| `--color-border-subtle` | `#D6DBE0` | Bordes de tabla, campos de formulario. |

### 4.2 Tipografía

- Familia: **Inter** (sans-serif), con fallback de sistema `system-ui, -apple-system, "Segoe UI", sans-serif`.
- Títulos: Inter **600**, 20/28 px, `letter-spacing: -0.01em`.
- Subtítulos: Inter **500**, 16/24 px.
- Cuerpo: Inter **400**, 14/20 px.
- Dato en tabla (monoespaciado para `application_id` y URIs): **JetBrains Mono 400**, 13/20 px.

### 4.3 Grilla y espaciado

- Unidad base: **8 px**. Escala: 4, 8, 12, 16, 24, 32, 48 px.
- Contenedor de formulario de login: ancho máximo 360 px, padding 32 px.
- Contenedor de `auth-admin-ui`: grid de 12 columnas, gutter 16 px, padding de página 24 px; ancho máximo 1440 px.
- Puntos de quiebre: 480 px (compacta), 960 px (tableta), 1440 px (escritorio).

### 4.4 Guías estéticas y estados

- Esquinas: 6 px en campos y botones, 8 px en tarjetas y paneles de `auth-admin-ui`.
- Sin efectos de desenfoque (blur) en superficies de datos; el desenfoque queda reservado, si se usa, para el overlay de carga.
- Estados hover/focus/disabled siempre definidos para todo control interactivo; el foco de teclado es visible (outline 2 px `--color-action`).
- Los mensajes de error se muestran junto al campo y se anuncian con `aria-live="assertive"`.
- El microfront de login expone únicamente: logo de la institución, campos de credencial, acción primaria, enlace de recuperación y aviso de privacidad; no navegación ni contenido institucional.
- Los textos de la interfaz se redactan en español y evitan jerga de proveedor: nunca se muestra "SAML", "PKCS12" ni "WSO2" al usuario final; la terminología visible es "usuario", "contraseña" y "verificación en dos pasos".

## 5. Reglas de negocio

> El documento fuente no codifica reglas con formato `RN-xx`; las reglas siguientes derivan de §1, §2, §3.1, §4.4 y §4.5 y se trazan contra los RF/RNF canónicos de §4.4 (ids de §4.4; la matriz no se duplica aquí).

- **RN-DR-001 — Enrutamiento por `application_id`.** Toda solicitud de autenticación se enruta al proveedor de identidad determinado por la regla configurada para el `application_id` registrado en la Base de Datos Interna de Aplicaciones. Si el `application_id` no existe o está inactivo, la solicitud se rechaza y se registra el evento. (RF-001, DEC-001)
- **RN-DR-002 — Canal único por aplicación.** El canal de autenticación de cada aplicación es Entra ID o WSO2, no ambos a la vez; la plataforma no encadena ni hace failover entre proveedores. (RF-006, RF-007, DEC-005)
- **RN-DR-003 — Internos hacia Entra ID.** Las autenticaciones de colaboradores internos se canalizan hacia Microsoft Entra ID, apalancando sus flujos oficiales y MFA nativo; el MFA es exclusivamente el que Microsoft Entra ID provee de forma nativa. (RF-006, §4.7)
- **RN-DR-004 — Externos hacia WSO2.** Las autenticaciones de usuarios externos (banca de personas y empresas) se canalizan y adaptan hacia la infraestructura local de WSO2, y solo a través del enlace privado Axtel. (RF-007, RNF-002)
- **RN-DR-005 — Abstracción del proveedor.** El consumidor nunca ve el protocolo ni el proveedor: `auth-consumer` expone una interfaz y librería unificadas; SAML 2.0, Client Credentials, PKCS12 y OIDC quedan encapsulados en el módulo correspondiente. (RF-008, DEC-006)
- **RN-DR-006 — Token normalizado.** Tras completarse satisfactoriamente el flujo con el proveedor, el sistema emite o transforma tokens normalizados (JWT) y solo se aceptan tokens cuya firma, vigencia y claims han sido verificados criptográficamente. (RF-003, RF-004)
- **RN-DR-007 — Centralización del catálogo.** La matriz de aplicaciones autorizadas —`application_id`, llaves, secretos, URIs de retorno y canal— reside únicamente en la Base de Datos Interna; los aplicativos cliente no resguardan credenciales sensibles en frontends ni configuraciones locales. (RNF-001, DEC-005)
- **RN-DR-008 — Resguardo de secretos.** Las credenciales y variables sensibles se resguardan en OpenShift Secrets dentro del namespace `authenticator`; la integración con CyberArk no aplica en Fase 1. (RNF-001, DEC-004)
- **RN-DR-009 — Aislamiento de WSO2.** WSO2 no está expuesta a internet y su acceso se restringe exclusivamente al tráfico originado desde el clúster ARO. (RNF-002)
- **RN-DR-010 — Aislamiento del namespace.** El namespace `authenticator` no se expone públicamente; los aplicativos cliente consumen la fachada mediante comunicación interna o microfront. (RNF-003)
- **RN-DR-011 — Exposición autorizada.** El WAF App Gateway de Azure expone únicamente las rutas explícitamente autorizadas del namespace `authenticator`. (RNF-004)
- **RN-DR-012 — Administración protegida.** El acceso a `auth-admin-ui` se autoriza exclusivamente por roles y claims de usuario en Microsoft Entra ID; toda alta o actualización del catálogo de aplicaciones queda registrada. (RF-005, DEC-006)
- **RN-DR-013 — Auditoría obligatoria.** Cada transacción de autenticación relevante —éxito, fallo, rechazo de aplicación deshabilitada, error de IdP— se registra de forma centralizada para trazabilidad y control. (RF-005)
- **RN-DR-014 — Alta disponibilidad.** Los microservicios en ARO se despliegan con múltiples réplicas y políticas de autorrecuperación. (RNF-005)
- **RN-DR-015 — Presupuesto de latencia.** El tiempo de respuesta propio de la fachada `auth` es inferior a 150 ms; la latencia de los IdPs externos queda excluida de esa medición. (RNF-006)
- **RN-DR-016 — Aislamiento de formularios.** La captura de credenciales de WSO2 ocurre únicamente en el microfront desacoplado estándar o mediante consumo directo de APIs por aplicaciones con pantalla propia; no se desarrollan formularios adicionales. (RF-007, RF-008, §4.7)

## 6. Casos de borde y gestión de errores

> Casos derivados de los flujos descritos en §1, §2, §3.1, §4.4 y §4.5. No hay tabla de errores en el documento fuente; cada caso debe quedar cubierto por una prueba automatizable y referenciado en el change correspondiente.

| # | Caso | Comportamiento esperado | Requisito |
|---|---|---|---|
| CB-01 | `application_id` inexistente | Rechazar con error de aplicación no registrada (HTTP 401/403, sin revelar la existencia del catálogo). Registrar el evento en auditoría. | RF-001, RF-005 |
| CB-02 | Aplicación registrada pero inactiva | Rechazar la autenticación con mensaje genérico y registrar el evento con motivo `APP_INACTIVE`. | RF-001, RF-005 |
| CB-03 | Credenciales inválidas en WSO2 | Mostrar el mensaje de error en el microfront, sin revelar si el usuario existe; no registrar la contraseña en ningún log. | RF-007, RNF-001 |
| CB-04 | MFA nativo de Entra ID rechazado o cancelado | Propagar el resultado o la cancelación a la app cliente sin emitir token; no reintentar automáticamente ni pedir un segundo factor propio. | RF-006, §4.7 |
| CB-05 | Token recibido con firma inválida, expirado o con claims incorrectos | Rechazar el token sin emitir nada; registrar el intento con motivo de verificación fallida. | RF-003 |
| CB-06 | URI de retorno no autorizada para el `application_id` | Rechazar la redirección (evitar open redirect); registrar el evento. | RF-001, RNF-003 |
| CB-07 | WSO2 inalcanzable por Axtel (timeout / firewall) | Devolver error de proveedor no disponible con mensaje al usuario, sin filtrar detalles de red; registrar el evento con causa; aplicar reintento acotado y circuit breaker. | RF-007, NOTE-002 |
| CB-08 | Entra ID inalcanzable | Comportamiento análogo a CB-07, con el mensaje orientado a reintento posterior. | RF-006 |
| CB-09 | Pérdida de conectividad entre el microfront y la fachada | El microfront conserva los datos capturados, reintenta de forma acotada y muestra un aviso de indisponibilidad sin perder la captura. | RF-008, RNF-006 |
| CB-10 | Firma del token de aplicación (client secret / PKCS12) incorrecta o rotada | Rechazar la llamada con error de autenticación de cliente, sin fallback a un canal alternativo. | RF-001, RF-004 |
| CB-11 | Registro de auditoría no disponible | Registrar el evento en cola local persistida y reintentar; nunca descartar silenciosamente el evento. | RF-005 |
| CB-12 | Usuario de `auth-admin-ui` sin rol/claim de Entra ID | Denegar el acceso a la pantalla y a las operaciones de administración; registrar el intento. | RF-005, RNF-003 |
| CB-13 | Alta disponibilidad: caída de una réplica | La solicitud se reasigna a otra réplica sin que el usuario perciba reintentos ni pierda la sesión. | RNF-005 |
| CB-14 | Dependencia externa lenta (latencia de IdP) | El tiempo de espera de la fachada se mantiene acotado y se registra la latencia por salto, sin computarla en el límite propio de 150 ms. | RNF-006, SUG-004 |

## 7. Límites de autonomía del agente (Agent Boundaries)

### Always (obligatorio, automático)

1. Leer los tres specs (product, architecture, modules) y las referencias de assets antes de escribir código; todo endpoint, mapper y regla debe poder rastrearse a un RF/RNF de `project-spec.json`.
2. Usar el stack fijado en `specs/architecture` §2 y parametrizar toda configuración por ambiente (DEV, UAT/QA, PROD) según §3.2 del documento.
3. Resolver credenciales, llaves y URIs sensibles desde OpenShift Secrets del namespace `authenticator`; nunca hardcodearlas ni entregarlas al aplicativo cliente (RNF-001).
4. Verificar criptográficamente firma, vigencia y claims de todo token antes de aceptarlo (RF-003, RF-004).
5. Registrar los eventos de autenticación en el registro centralizado de auditoría antes de responder al cliente (RF-005).
6. Mantener la abstracción de proveedores: el código de `auth-consumer` y de las apps cliente nunca habla SAML/PKCS12/OIDC crudo contra Entra ID o WSO2 (RF-008).
7. Exponer únicamente rutas explícitamente autorizadas del namespace `authenticator` y mantener WSO2 y el namespace en aislamiento (RNF-002, RNF-003, RNF-004).
8. Citar `RF-xxx`/`RNF-xxx` y el caso de borde correspondiente en el código, los tests y la descripción del change.

### Ask first (requiere confirmación humana)

1. Cambiar el stack impuesto (Spring Boot/Java) o agregar dependencias nuevas no contempladas en el documento.
2. Modificar el modelo de la Base de Datos Interna de Aplicaciones o su motor, o agregar campos al catálogo de aplicaciones.
3. Habilitar rutas nuevas en el WAF App Gateway o en el WAF Radware, o cambiar reglas de exposición.
4. Ampliar el alcance de Fase 1 hacia lo enumerado en §3.2 (Out of Scope).
5. Cambiar el destino, el formato o la retención del registro centralizado de auditoría (OQ-006).
6. Promover a requisito cualquier sugerencia `SUG-xxx` de `project-spec.json`.

### Never (prohibición absoluta)

1. Versionar secretos, llaves privadas, contraseñas o cadenas de conexión en el repositorio, en bundles de front o en logs.
2. Exponer el namespace `authenticator` ni la plataforma WSO2 a internet, ni por rutas no autorizadas del WAF.
3. Implementar pantallas propias de login o MFA para el flujo de Entra ID, ni portales de acceso para usuarios finales fuera de `auth-consumer`.
4. Modificar el código de aplicaciones legadas alojadas en Exalogic u OC3.
5. Reconfigurar, actualizar o dar mantenimiento a WSO2; sincronizar, migrar o depurar directorios de identidad; administrar usuarios, contraseñas, grupos, roles corporativos o MFA.
6. Integrar CyberArk en Fase 1.
7. Editar a mano `user_stories`, `traceability` ni `changes_index` en `project-spec.json` (se sincronizan solos).
8. Ejecutar los despliegues en DEV, QA y PROD ni la habilitación de infraestructura de ARO (corresponde a Monex, §4.7).

## 8. Referencias (assets)

> Asset: [Arquitectura 1.png](../../../assets/Arquitectura%201.png) — diagrama de arquitectura del módulo Authenticator (componentes, flujo de tráfico y capas WAF / ARO / centro de datos local) que respalda §2 "Arquitectura propuesta" y el Anexo A de §9. Precedencia: el documento manda.
> Asset: [Arquitectura 2.png](../../../assets/Arquitectura%202.png) — diagrama complementario de la arquitectura y del flujo de autenticación (internos hacia Entra ID, externos hacia WSO2 por Axtel) que respalda las RN-DR-001 a RN-DR-004 y el alcance de `entra-id-auth` y `wso2-auth`. Precedencia: el documento manda.
> Asset: [Propuesta Monex Login Centralizado - Version Equipo (1).pdf](../../../assets/Propuesta%20Monex%20Login%20Centralizado%20-%20Version%20Equipo%20%281%29.pdf) — documento fuente de la Fase 1; origen de RF-001..RF-008, RNF-001..RNF-006, criterios de aceptación y fuera de alcance. Precedencia: el documento manda.
