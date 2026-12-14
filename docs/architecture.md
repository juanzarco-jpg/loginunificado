# Arquitectura de la plantilla — Módulo Authenticator (F0)

Esta documentación describe la estructura entregada por la fase F0 (M0 — Fundación). Los flujos
funcionales de autenticación se implementan en fases posteriores (F1..F7); esta plantilla solo prepara
la frontera, los contratos y la configuración.

## 1. Estructura del monorepo

```
loginunificado/
├── pom.xml                     POM padre (BOM de Spring Boot 3.3.5, Java 21)
├── mvnw / mvnw.cmd             Maven Wrapper (sin pasos manuales)
├── .mvn/wrapper/               Distribución de Maven (3.9.9, con SHA-256 verificado)
├── auth-service/               Microservicio fachada (M0..M6, este change)
├── auth-admin-ui/              (M7, pendiente — ver OQ-004)
├── auth-consumer/              (M8, pendiente — ver OQ-004)
├── database/                   Migraciones Flyway versionadas
├── deploy/                     Manifiestos declarativos de ARO
├── docs/                       Esta documentación
├── config/                     Spotless, Checkstyle y supresiones de dependency-check
├── tests/e2e/                  (F7, pendiente)
└── .devspace/                  Specs, change y artefactos SDD
```

## 2. Frontera de paquetes (specs/architecture §3, §3.2)

El paquete raíz es `com.monex.auth`, con la modularidad del namespace `authenticator`:

| Paquete | Módulo spec | Contenido |
|---|---|---|
| `config` | M0 | Propiedades tipadas, beans de seguridad, secretos y validadores |
| `common.dto` | M0 | Tipado global (`AuthenticationChannel`) |
| `common.error` | M0 | `ErrorCode`, `ApiException`, sobre `ApiErrorResponse` y `GlobalExceptionHandler` |
| `common.context` | M0 | `RequestContext` y su provider |
| `common.security` | M0 | `RequestContextFilter` (X-Correlation-Id) y `PlaceholderSecretResolver` |
| `common.validation` | M0 | Validadores compartidos (una sola implementación, usada por M1, M6 y M7) |
| `routing` | M1 | Contrato `IdentityProvider` y `RoutingRule` |
| `entra` | M2 | Adaptador `entra-id-auth` (delineado, sin lógica) |
| `wso2` | M3 | Adaptador `wso2-auth` (delineado, sin lógica) |
| `token` | M4 | Contrato `TokenService` y modelos canónicos |
| `audit` | M5 | Contrato `AuditRecorder` y `AuditEvent` |
| `registry` | M6 | Entidad, repositorio y contratos del catálogo |
| `web` | — | Endpoints HTTP actuales |

Regla de imports (verificada por `PackageBoundaryArchitectureTest`):
- `entra/` y `wso2/` no se referencian desde fuera de su propio paquete.
- `common/dto`, `common/validation`, `token/model` y `routing/RoutingRule` son lógica pura: sin
  dependencias del framework web ni de persistencia.
- `AuthenticationChannel` vive en `common/dto` (tipado global de M0) para evitar dependencias inversas
  entre `routing` y `token/model`.

## 3. Stack (specs/architecture §2.1)

Java 21 LTS, Spring Boot 3.3.5, Spring Security 6.3.x (resource server OAuth2/JWT, SAML2 SP), Nimbus
JOSE+JWT 9.37.3, Bouncy Castle 1.78.1 (PKCS12), Resilience4j 2.2.0, Flyway 10.10.0, PostgreSQL JDBC
42.7.4, Actuator/Micrometer. En pruebas: JUnit 5, Testcontainers 1.20.3 (PostgreSQL), WireMock 3.9.2.

Desviación registrada: el spec §2.1 fijaba Java 17.0.11; la plantilla usa **Java 21** por indicación
del equipo (OQ-002 sigue abierta hasta confirmar la versión exacta).

Nota: OpenSAML (dependencia transitiva de Spring Security SAML2 SP) no está en Maven Central; el POM
padre declara el repositorio oficial de Shibboleth.

## 4. Seguridad de la plantilla

`SecurityConfig` publica `actuator/health` y `actuator/info`, protege el resto con resource server JWT
(JWKS parametrizado por ambiente vía `JwtDecoderConfig`) y expone la ruta protegida de prueba
`/api/v1/internal/ping`. `RequestContextFilter` genera/propaga `X-Correlation-Id`. Los flujos OIDC/SAML
reales llegan en F3.
