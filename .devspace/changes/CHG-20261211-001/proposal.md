# Proposal - CHG-20261211-001

## Title
plantilla — Inicialización de la plantilla base del monorepo del módulo Authenticator (M0 — Fundación / Fase F0)

## Summary
Inicializa la plantilla base del monorepo del módulo Authenticator (POM padre, módulo `auth-service` arrancable con Java 21 / Spring Boot 3.3.5 / Spring Security 6.3.4, Spring Security con resource server, configuración multi-ambiente `dev|qa|prod` fail-fast por secretos, esquema PostgreSQL con Flyway, manifiestos ARO en `deploy/`, quality gate `./mvnw clean verify` y documentación en `docs/`). Es la fase F0 (M0 — Fundación) de `specs/modules` §6, que desbloquea F1..F7. No incluye lógica de autenticación, integración real con Entra ID/WSO2, front (M7/M8) ni despliegues en ambientes.

## Estado real del repo (verificado)
El repositorio **no contiene código de aplicación todavía**. El inventario completo del árbol es:

- `.devspace/` — `project-spec.json`, `project-spec.schema.json`, `story.schema.json`, `specs/{product,architecture,modules}/spec.md`, `stories/US-001/story.json`, `traceability/index.json`, `meta.json`.
- `assets/` — `Arquitectura 1.png`, `Arquitectura 2.png`, `Propuesta Monex Login Centralizado - Version Equipo (1).pdf`.
- `.agent/workflows/` — flujos DevSpace (qopa-change, qopa-implement, …).
- `skill/` — SKILL.md, `references/`, `scripts/`.
- `README.md`, `.github/modernize/…`.

Consecuencia: **no hay POM, ni código Java, ni `database/`, ni `deploy/`, ni `docs/`**. Este change es de creación desde cero (greenfield), no de refactor. La estructura objetivo no es una hipótesis: es la de `specs/architecture` §3 (árbol de directorios con `loginunificado/`, `pom.xml`, `auth-service/`, `auth-admin-ui/`, `auth-consumer/`, `database/`, `deploy/`, `docs/`, `tests/e2e/`) y de `specs/architecture` §2 (versiones exactas), §4 (bootstrap), §5 (comandos), §6 (estrategia de pruebas), §7 (estilo de código) y §7.1 (formateo y static analysis).

## Target Stories
- US-001 — Inicializar la plantilla base del proyecto en Java 21 + Spring Boot + Spring Security (M0 — Fundación).

## Goals
1. Dejar un monorepo Maven arrancable con un único comando (`./mvnw clean verify`) que compile, pruebe y valide estilo y dependencias (AC-01).
2. Fijar el toolchain Java 21 (`maven.compiler.release=21`), Spring Boot 3.3.5 y Spring Security 6.3.4, alineados con `specs/architecture` §2 (AC-02).
3. Crear el POM padre con BOM/gestión de dependencias y el módulo `auth-service` con `AuthApplication` y los directorios del monorepo (`database/`, `deploy/`, `docs/`, `tests/e2e/`, placeholders `auth-admin-ui/` y `auth-consumer/`) (AC-03).
4. Preparar la frontera de paquetes del namespace `authenticator` (`config`, `common`, `routing`, `entra`, `wso2`, `token`, `audit`, `registry`, `web`) con `entra/` y `wso2/` detrás de la interfaz `IdentityProvider` y sin dependencias inversas (AC-04, regla de imports de `specs/architecture` §3.2).
5. Habilitar Spring Security con cadena de filtros y resource server, y validar con pruebas de integración que una ruta protegida responde 401 sin token y 200 con token válido (AC-05).
6. Declarar el stack completo del §2 sin dependencias fuera de esa tabla: OAuth2 Client/Resource Server, SAML2 SP, Nimbus JOSE+JWT, Bouncy Castle, Spring Data JPA + Flyway + driver PostgreSQL, Resilience4j, Testcontainers y WireMock (AC-06).
7. Implementar configuración multi-ambiente con perfiles explícitos `dev`, `qa`, `prod`, `@ConfigurationProperties` para `monex.entra.*`, `monex.wso2.*`, `monex.registry.*`, `monex.token.signing.*`, `monex.audit.*`, `monex.secrets.*`, y arranque fail-fast si falta un secreto obligatorio o el perfil (AC-07, AC-08).
8. Diferenciar los tres ambientes por configuración (DEV → instancias de prueba, QA/UAT → homologación, PROD → ARO con réplicas y secretos) (AC-09).
9. Configurar PostgreSQL con `ddl-auto=validate` y migraciones Flyway versionadas en `database/`; probar la creación del esquema base (catálogo de aplicaciones y `audit_event`) con Testcontainers (AC-10).
10. Entregar manifiestos declarativos de ARO en `deploy/` (Deployment con réplicas múltiples, probes sobre `/actuator/health/*`, `PodDisruptionBudget`, Route, NetworkPolicy) que referencian OpenShift Secrets, sin desplegar (AC-11).
11. Garantizar el quality gate: `./mvnw clean verify` con Spotless/Checkstyle en fase `validate`, escaneo de dependencias sin hallazgos críticos/altos, y fallos ante estilo, tests rojos o CVEs (AC-14).
12. Documentar en `docs/`: arquitectura de la plantilla, contrato de configuración por ambiente, mecanismo de resolución de secretos y runbook de arranque local (AC-13).

## Non-Goals
- Lógica funcional de autenticación, enrutamiento por `application_id`, emisión/verificación de tokens y escritura de auditoría: son M1, M4, M5 (AC-12).
- Integración real con Microsoft Entra ID y WSO2 por enlace privado Axtel: solo configuración, contratos y dependencias (la conectividad Axtel se valida con el script de CS-11).
- Implementación de `auth-admin-ui` (M7) y `auth-consumer` (M8): solo placeholders de directorio, sin código de front.
- Modelado definitivo del catálogo de aplicaciones, pantallas propias de login/MFA y lógica de negocio de banca.
- Despliegues en DEV, QA/UAT y PROD, habilitación de infraestructura del clúster ARO y reglas del WAF: responsabilidad de Monex (§4.7 fuera de alcance, DEC-009).
- Integración con CyberArk (etapa posterior, DEC-004), gestión de usuarios/grupos/roles corporativos y MFA propio.
- Pruebas E2E de navegador, de estrés y rendimiento (F7) y escaneo de vulnerabilidades a nivel de release (se mantiene el gate de dependencias en el build).

## Riesgos
| Riesgo | Impacto | Mitigación en este change |
|---|---|---|
| **Desviación de versión de Java**: `specs/architecture` §2.1 fija Java **17.0.11** `[derivado]` (OQ-002 abierta), mientras US-001 pide **Java 21** por indicación del equipo | Inconsistencia entre el spec y el código; `specs/modules` §6.2 exige cerrar OQ antes de iniciar F0 | Se implementa Java 21 (indicación del equipo, compatible con Spring Boot 3.3.5) y se deja **anotada la desviación** en `notes` de la historia y en `design.md`; la actualización de `specs/architecture` §2.1 y el cierre de OQ-002 son paso explícito de `plan.md` |
| **Motor de BD no confirmado** (OQ-003): PostgreSQL 16 `[derivado]` | Si Monex define otro motor, el esquema y las migraciones hay que rehacer | Se entrega solo el **esquema base** con migraciones Flyway y una entidad de ejemplo del catálogo, sin fijar el modelo definitivo; el motor queda parametrizado y la decisión marcada como "Ask first" |
| **Dependencia de infraestructura de Monex** (NOTE-002, NOTE-003): namespace, Secrets y permisos no están disponibles al inicio | El arranque fail-fast (AC-08) no puede validarse contra OpenShift real | Los secretos se resuelven por `secretRef` + rutas de archivo montadas, con stubs locales de prueba en `dev` que **no** contienen credenciales reales; la validación real queda en el checklist de validación del `plan.md` |
| **Placeholders de front sin stack confirmado** (OQ-004) | Crear scaffolding de Angular podría obligar a retrabajo | Solo se crean directorios con un `README.md` que declara el stack *pendiente de OQ-004*; ningún `package.json` ni código de front |
| **Scope creep hacia F1+** | La plantilla crecería con lógica de negocio, violando §6.2 de `specs/modules` | `Non-Goals` explícito y `tasks.json` limitado a infraestructura, configuración, esquema, seguridad base y quality gate; la lógica de F1..F7 vive en changes posteriores |
| **Escaneo de dependencias con falsos positivos** en fase de build | Bloquea el pipeline sin valor real | El escaneo se configura en modo `failOnHigh` con supresión documentada y fecha, nunca con `ignore` global |
| **Exposición involuntaria del namespace** (RNF-003, RNF-004) | Riesgo de seguridad | `deploy/` incluye NetworkPolicy restrictiva por defecto y las rutas quedan parametrizadas; no se autoriza ninguna ruta en el WAF (responsabilidad de Monex) |

## Trazabilidad
US-001 ↔ RF-001..RF-008, RNF-001, RNF-002, RNF-003, RNF-005, RNF-006 (la HU habilita los contratos y la infraestructura que esos requisitos necesitan; la lógica funcional de cada RF se implementa en F1..F7). AC-01..AC-15 se cubren en `tasks.json`/`tests.json`.
