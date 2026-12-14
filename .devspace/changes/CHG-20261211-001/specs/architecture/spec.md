# Architecture Delta - CHG-20261211-001

## ADDED Requirements

- tech_stack: Java 21 LTS como plataforma de compilación y ejecución de la plantilla (toolchain y `maven.compiler.release=21` en el POM padre). El spec §2.1 fija 17.0.11: la desviación la ordena la historia (notes de US-001) y queda pendiente de cerrarse en OQ-002. Java 21 es LTS y compatible con Spring Boot 3.3.5.
- tech_stack: Repositorio Maven de Shibboleth en el POM padre: OpenSAML (dependencia transitiva de Spring Security SAML2 Service Provider) no se publica en Maven Central, de modo que el build de un clon limpio no resuelve sin él.
- module: M0 — Tipado global en `common/dto` (`AuthenticationChannel`): el canal de autenticación es compartido por routing, adaptadores y modelo canónico sin dependencias inversas entre `routing` y `token/model` (refuerza la regla de imports de specs/architecture 3.2).
- module: M0 — `PlaceholderSecretResolver`: resolución de secretos por nombre de Secret contra `monex.secrets.mount-root`, por ruta absoluta montada (POSIX y Windows) o por variable `MONEX_SECRET_<NOMBRE>`; `require()` lanza `MissingSecretException` con nombre lógico y referencia. Nunca lee properties planas.
- module: M0 — `EnvironmentProfileValidator`: arranque fail-fast si `SPRING_PROFILES_ACTIVE` falta o no es `dev|qa|prod`, y si un secreto de `monex.secrets.required` no resuelve.
- module: M0 — Validadores compartidos con una sola implementación por regla: `ApplicationIdValidator`, `RedirectUriValidator` (allowlist por ambiente y http solo en DEV), `AudienceValidator`, `TokenTtlValidator` (60–3600 s), `SecretRefValidator`, `ClientIdValidator`.
- module: M0 — Propiedades tipadas con validación JSR-380 para `monex.entra`, `monex.wso2`, `monex.registry`, `monex.token.signing`, `monex.audit`, `monex.secrets` y `monex.security` (JWKS del resource server parametrizado por ambiente).
- module: M0 — Quality gate verificable: Spotless (formato Eclipse, línea 120) + Checkstyle (métodos ≤50 líneas, complejidad ciclomática ≤10, sin imports comodín ni sin usar, sin campos mutables públicos) en la fase `validate`; JaCoCo con umbral 80% de líneas / 70% de ramas en `verify`; OWASP dependency-check activable con `-Psecurity-scan` (falla con CVSS ≥ 7, supresiones documentadas y fechadas).
- module: M0 — Pruebas sin red: test de arquitectura de frontera de paquetes, validación estructural de los manifiestos de ARO, prueba anti-secretos sobre los archivos de configuración y placeholders trazables por RF-001..RF-008 (etiquetados `placeholder`, excluidos de Failsafe).
- module: M0 — Esquema base PostgreSQL en `database/` (esquemas `registry` y `audit`): `registry_application` con checks de canal/estado/TTL, historial versionado JSONB y `audit_event` indexado por tiempo, aplicación y desenlace. Motor definitivo pendiente en OQ-003.

## MODIFIED Components

(ninguno — el change solo agrega la base; los RF/RNF existentes conservan su definición)

## Decisiones locales [derivado] a consolidar en apply

1. El motor PostgreSQL 16 de specs/architecture §10 se trata como derivado (OQ-003 abierto): el esquema entregado no fija el modelo definitivo.
2. La auditoría en Fase 1 vive en el esquema `audit` de la misma base interna; el destino definitivo sigue en OQ-006 (retención 365 días como default configurable).
3. La fila de ejemplo del catálogo (`V2__seed_reference_application.sql`) es de DEV, idempotente y solo con `credential_secret_ref`.
4. Los manifiestos de `deploy/` no se ejecutan desde el repositorio (DEC-009); la Route sin `host` y la NetworkPolicy con deny por defecto son la convención.
5. El escaneo OWASP corre fuera del build por defecto (`-Psecurity-scan`): la descarga del NVD rompería `./mvnw clean verify` sin API key y el AC-14 lo exige sin hallazgos críticos/altos.
6. Los perfiles `qa`/`prod` no exponen URIs con credencial; en PROD varios valores llegan por ConfigMap/env de ARO con defaults fijados en el YAML.
