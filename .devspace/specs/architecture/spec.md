# Architecture Spec — Monex Login Centralizado Único (Fase 1)

Fuente: `assets/Propuesta Monex Login Centralizado - Version Equipo (1).pdf`. Decisiones con id: `DEC-001`..`DEC-010` en `.devspace/project-spec.json`. Este spec es el **contrato de ingeniería** del módulo Authenticator; implementa los RF-001..RF-008 y RNF-001..RNF-006 definidos en `specs/product`.

> **Asset:** [Arquitectura 1.png](../../../assets/Arquitectura%201.png) — diagrama técnico de arquitectura (`auth-app`) del Anexo A de §9: separación de capas entre WAF Radware exterior, WAF App Gateway en Azure, clúster ARO con los namespaces `authenticator`, `banca`, `fx`, `trader`, `fx-admin`, enlace privado Axtel y componentes del centro de datos local (WSO2, Exalogic, OC3). Precedencia: el documento manda.
> **Asset:** [Arquitectura 2.png](../../../assets/Arquitectura%202.png) — diagrama complementario del flujo de autenticación y los componentes internos del namespace `authenticator`. Precedencia: el documento manda.
> **Asset:** [Propuesta Monex Login Centralizado - Version Equipo (1).pdf](../../../assets/Propuesta%20Monex%20Login%20Centralizado%20-%20Version%20Equipo%20%281%29.pdf) — documento fuente de la Fase 1; origen de RF-001..RF-008, RNF-001..RNF-006, criterios de aceptación, fuera de alcance y §2 "Arquitectura propuesta". Precedencia: el documento manda.

## 1. Enfoque técnico

**Monolito modular desplegado como microservicio fachada + módulos de identidad**, sobre Azure Red Hat OpenShift (ARO), en el namespace dedicado `authenticator`.

- **Microservicio fachada (`auth`)** — punto de entrada único. Recibe las solicitudes de autenticación de los aplicativos, inspecciona la llamada y evalúa la regla configurada para el `application_id` registrado en la Base de Datos Interna. Es la **única** superficie de autenticación consumida por las apps cliente (DEC-001).
- **Módulos de identidad** — `entra-id-auth` (identidad interna) y `wso2-auth` (identidad externa), que encapsulan los protocolos específicos de cada proveedor (DEC-002, DEC-003, DEC-006).
- **Servicios de soporte** — `token-service` (normalización/intercambio/emisión/verificación de JWT), `audit` (registro centralizado), `app-registry` (catálogo de aplicaciones y Base de Datos Interna).
- **Artefactos de UI** — `auth-admin-ui` (administración del catálogo, protegida con roles/claims de Entra ID) y `auth-consumer` (librería cliente + microfront de login desacoplado).

**Por qué este enfoque:**

1. El documento exige una "fachada de entrada única" con "lógica de enrutamiento" (§2) y un entregable llamado explícitamente "microservicio fachada" (§4.3, §8); un monolito de negocio completo desviaría el propósito.
2. La heterogeneidad de protocolos (OIDC nativo + MFA de Microsoft vs. SAML 2.0 / Client Credentials / PKCS12 contra WSO2) hace inviable un único cliente de IdP; la variante modular a nivel de componente es la mínima que permite encapsularlos (RN-DR-005) sin overhead de red entre módulos que comparten proceso.
3. **No es microservicio distribuido**: `entra-id-auth`, `wso2-auth`, `token-service`, `audit` y `app-registry` se despliegan en el **mismo namespace y, en Fase 1, en el mismo proceso/pod** que `auth`, con fronteras de paquete estrictas. La separación en microservicios independientes se deja preparada (contratos por interfaz) pero no es parte de Fase 1: no está en el documento y añade latencia contra el límite de 150 ms de RNF-006.
4. **No hay lógica de negocio de dominio**: el Authenticator es infraestructura de identidad. La lógica de negocio de banca/fx/trader permanece en las aplicaciones cliente; solo el microfront de login (captura de credenciales de WSO2) y la administración del catálogo se ejecutan en este lado.

## 2. Tech stack con versiones exactas

> **Estado:** el documento fuente **no fija versiones** (§2 y §3.1 describen arquitectura y protocolos, no framework). El stack de implementación es Spring Boot **por instrucción del equipo**. Las versiones marcadas `[derivado]` son propuesta y están sujetas a confirmación (OQ-002). No se agrega ninguna dependencia fuera de esta tabla sin "Ask first".

### 2.1 Runtime y framework (backend — `auth`, `entra-id-auth`, `wso2-auth`, `token-service`, `audit`, `app-registry`)

| Componente | Versión exacta `[derivado]` | Justificación / nota |
|---|---|---|
| Java (OpenJDK) | **21.x** (LTS) | Spring Boot 3.x requiere Java 17+; Java 21 es LTS y compatible con Spring Boot 3.3.5. **Desviación** respecto de la versión 17.0.11 originalmente propuesta: la ordena la historia US-001 (F0) y la implementación de la plantilla base; la versión exacta queda por confirmar en OQ-002. |
| Spring Boot | **3.3.5** | Base del microservicio fachada y de los módulos de identidad (DEC-007). |
| Spring Framework | **6.1.14** (transitivo de Boot 3.3.5) | Inyectado por el BOM de Spring Boot; no se fija aparte. |
| Spring Security | **6.3.4** (transitivo de Boot 3.3.5) | OAuth2 Resource Server (validación JWT), SAML2 Service Provider (WSO2), WebSecurity. |
| Spring Web MVC / WebFlux | **6.1.14** (transitivo) | Endpoints REST internos estandarizados (RF-001). |
| Spring Data JPA | **3.3.5** (transitivo) | Acceso a la Base de Datos Interna de Aplicaciones (DEC-005). |
| Flyway | **10.10.0** | Migraciones de esquema versionadas de la base interna (SUG-002). |
| PostgreSQL JDBC Driver | **42.7.4** | Motor de la Base de Datos Interna `[derivado]` — OQ-003. |
| Nimbus JOSE+JWT | **9.37.3** | Emisión y **verificación criptográfica** de JWT: firma, vigencia, claims (RF-003, RF-004). |
| Spring Security SAML2 Service Provider | **6.3.4** (transitivo) | Integración SAML 2.0 con WSO2 (RF-002, RF-007). |
| Bouncy Castle | **1.78.1** | Lectura/validación de keystore **PKCS12** de las aplicaciones cliente (RF-002). |
| Resilience4j | **2.2.0** | Circuit breaker y reintento acotado hacia WSO2/Entra ID (CB-07, CB-08). |
| Micrometer / Actuator | **1.13.6** (transitivo) | Métricas y health checks (RNF-006, §11 Observabilidad). |
| Logback | **1.5.11** (transitivo) | Logging estructurado de eventos de auditoría; sin secretos en logs. |
| JUnit 5 | **5.10.3** (transitivo de `spring-boot-starter-test`) | Pruebas unitarias y de integración. |
| Testcontainers | **1.21.4** `[derivado]` | PostgreSQL efímero para pruebas de integración del catálogo y de auditoría. Actualizado desde 1.20.3 en el change CHG-20261211-001: el cliente Java embebido de 1.20.3 no negocia con motores Docker 29.x. |
| WireMock | **3.9.2** `[derivado]` | Simulación de Entra ID y WSO2 en pruebas (SAML/OIDC/HTTP). |

### 2.2 Frontend (`auth-admin-ui`, `auth-consumer`)

> **Estado:** el documento no indica framework de UI ni empaquetado (OQ-004). Propuesta `[derivado]`, sujeta a confirmación.

| Componente | Versión exacta `[derivado]` | Nota |
|---|---|---|
| Node.js | **20.16.0** (LTS) | Build de los bundles de front. |
| TypeScript | **5.5.4** | Tipado estricto del microfront y de la UI de administración. |
| Angular | **18.1.1** | `auth-admin-ui` y microfront de login (Angular + **Module Federation** 18.1.1 para el microfront desacoplado). |
| Angular Material | **18.1.1** | Componentes base; los tokens de color/tipografía de `specs/product` §4 se sobrescriben por tema propio. |
| Vitest | **2.1.1** | Pruebas unitarias de front. |
| Playwright | **1.46.1** | Pruebas E2E de los flujos de login (CS-04) — se ejecutan bajo demanda, no en el ciclo de build por defecto. |

### 2.3 Plataforma e infraestructura

| Elemento | Versión / configuración | Fuente |
|---|---|---|
| Azure Red Hat OpenShift (ARO) | OpenShift **4.15.x** `[derivado]` | §2, §3.1; versión a confirmar con Monex. |
| Microsoft Entra ID | OIDC nativo; MFA gestionado por Microsoft | §1, §2 (RF-006, DEC-002). |
| WSO2 | on-premise; protocolos SAML 2.0, Client Credentials, PKCS12, OIDC | §2 (RF-007, DEC-003). |
| Enlace privado Axtel | ARO ↔ centro de datos local | §2, RNF-002. |
| OpenShift Secrets | Resguardo de credenciales y variables sensibles | §2, RNF-001, DEC-004. |
| WAF Radware + Azure WAF App Gateway | Perímetro institucional y control de exposición del namespace | §2, RNF-004, DEC-008. |
| Contenedores | OpenJDK 21 (imagen base), runtime sin shell, usuario no root | RNF-001, RNF-005; coherente con §2.1 (Java 21). |

> **Repositorios Maven adicionales:** el POM padre declara el repositorio de Shibboleth porque OpenSAML (dependencia transitiva de Spring Security SAML2 Service Provider) no se publica en Maven Central; sin él, el build de un clon limpio no resuelve. El escaneo OWASP de dependencias queda fuera del build por defecto (`-Psecurity-scan`): la descarga del NVD requiere `NVD_API_KEY` y rompería `./mvnw clean verify` sin ella.

### 2.4 Protocolos y contratos criptográficos

| Contrato | Formato | Uso |
|---|---|---|
| Token de sesión para app cliente | **JWT** firmado (RS256 `[derivado]`, clave RSA-2048 en OpenShift Secrets) | RF-004: emisión/intercambio de tokens normalizados. |
| Token del IdP | OIDC id_token / access_token de Entra ID; tokens de WSO2 | RF-002, RF-006, RF-007. |
| SAML 2.0 | Assertion XML firmada, firmante del SP con keystore PKCS12 | RF-007. |
| Client Credentials | `client_id` / `client_secret` (o PKCS12) por `application_id` | RF-001, RF-007. |

## 3. Estructura y capas

Raíz del repositorio del microservicio (Monex: "código fuente completo ... depositado en los repositorios oficiales de Monex", §4.3 entregable 1).

```
loginunificado/                     # monorepo del módulo Authenticator
├── pom.xml                         # POM padre (BOM de Spring Boot 3.3.5)
├── auth-service/                   # M1..M6 — un solo proceso Spring Boot
│   └── src/main/java/com/monex/auth/
│       ├── AuthApplication.java            # @SpringBootApplication (arranque)
│       ├── config/                         # M0 — configuración multi-ambiente
│       │   ├── SecurityConfig.java         # cadena de filtros, resource server
│       │   ├── EntraIdProperties.java      # @ConfigurationProperties(prefix="monex.entra")
│       │   ├── Wso2Properties.java         # @ConfigurationProperties(prefix="monex.wso2")
│       │   ├── RegistryProperties.java     # @ConfigurationProperties(prefix="monex.registry")
│       │   └── OpenShiftSecretsConfig.java # backed by Secret (RNF-001)
│       ├── common/                          # M0 — contratos y utilería compartida
│       │   ├── dto/                         # request/response DTOs (contratos API)
│       │   ├── error/                       # ApiException, GlobalExceptionHandler
│       │   ├── context/                     # RequestContext (application_id, correlationId)
│       │   └── security/                    # filtros: mTLS de servicio, correlation id
│       ├── routing/                         # M1 — enrutamiento inteligente
│       │   ├── AuthenticationRouter.java    # resuelve canal por application_id
│       │   ├── RoutingRule.java             # modelo de regla (canal + proveedor)
│       │   └── RoutingException.java
│       ├── entra/                           # M2 — identidad interna
│       │   ├── EntraOidcClient.java         # OIDC nativo (auth code + PKCE)
│       │   ├── EntraMfaRedirector.java      # redirección a pantallas nativas (DEC-002)
│       │   └── EntraTokenMapper.java        # id_token de Entra → JWT normalizado
│       ├── wso2/                            # M3 — identidad externa
│       │   ├── Wso2SamlClient.java          # SAML 2.0 (SP)
│       │   ├── Wso2ClientCredentialsClient.java
│       │   ├── Wso2Pkcs12KeyStoreProvider.java
│       │   ├── Wso2OidcClient.java
│       │   └── Wso2TokenMapper.java
│       ├── token/                           # M4 — token-service
│       │   ├── TokenNormalizer.java         # claims → modelo canónico
│       │   ├── TokenIssuer.java             # firma y emisión de JWT (RF-004)
│       │   ├── TokenVerifier.java           # firma + vigencia + claims (RF-003)
│       │   └── model/CanonicalClaims.java
│       ├── audit/                           # M5 — registro centralizado
│       │   ├── AuditEvent.java             # evento de auditoría
│       │   ├── AuditRecorder.java          # escritura + cola de reintento (CB-11)
│       │   └── AuditRepository.java
│       ├── registry/                        # M6 — Base de Datos Interna
│       │   ├── ApplicationEntity.java
│       │   ├── ApplicationRepository.java
│       │   ├── CredentialReference.java    # referencia a OpenShift Secret, no el valor
│       │   └── ApplicationService.java      # CRUD para auth-admin-ui
│       └── web/                             # M1 — superficie HTTP (RF-001)
│           ├── AuthController.java          # POST /api/v1/auth/{application_id}/login
│           ├── CallbackController.java      # GET  /api/v1/auth/{application_id}/callback
│           ├── TokenController.java         # POST /api/v1/auth/introspect
│           └── AdminController.java         # CRUD catálogo (protegido por RBAC)
├── auth-admin-ui/                  # M7 — Angular 18 (pantalla de administración)
├── auth-consumer/                  # M8 — librería cliente + microfront de login
│   ├── src/lib/                    # API TypeScript (interfaces de auth-consumer)
│   ├── src/microfront/             # Angular Module Federation (login WSO2)
│   └── src/sdk/                    # cliente Java para apps backend
├── database/                       # migraciones Flyway (V1__schema.sql…)
├── deploy/                         # manifiestos OpenShift: Deployment, Route, NetworkPolicy, Secret refs
├── docs/                           # arquitectura, contrato de API, runbooks
└── tests/e2e/                      # Playwright + pruebas de rendimiento (§4.2)
```

### 3.1 Regla de aislamiento del dominio

No aplica literalmente (no hay dominio de negocio), pero sí una regla equivalente de **pureza de la capa de dominio técnico**:

- `common/dto`, `token/model` y `routing/RoutingRule` son **lógica pura**: sin anotaciones de persistencia, sin acceso a red ni a variables de entorno, sin dependencias de framework web. Se prueban con JUnit puro sin contexto de Spring.
- Los adaptadores (`entra/`, `wso2/`, `registry/`, `audit/`) dependen de `common/` y de `token/`; nunca al revés.
- Ninguna clase de `entra/` ni de `wso2/` es referenciada desde fuera de su propio módulo: el enrutamiento se hace por la interfaz `IdentityProvider` (§4 del spec de módulos), lo que materializa la abstracción de RN-DR-005 / RF-008.

### 3.2 Dependencias entre capas (regla de imports)

```
web ──▶ routing ──▶ (IdentityProvider) ──▶ entra | wso2 ──▶ token ──▶ common
                    │
                    └──▶ registry (app-registry)
audit ◀── (invocado por web/routing/token, sin dependencia inversa)
```

## 4. Arranque (bootstrap)

1. **Arranque del proceso**: `AuthApplication` (`@SpringBootApplication`) carga el auto-configuración de Spring Boot 3.3.5.
2. **Perfil de ambiente**: se activa el perfil por variable de entorno `SPRING_PROFILES_ACTIVE` (`dev`, `qa`, `prod`), según §3.2 del documento (DEV → instancias de prueba de Entra ID y WSO2 Dev; UAT/QA → secretos y URIs de homologación; PROD → ARO con réplicas múltiples, conectividad endurecida por Axtel y secretos en OpenShift Secrets / CyberArk). La selección de perfil **nunca** se deduce por heurística: es explícita y falla el arranque si no está definida.
3. **Carga de configuración**: `@ConfigurationProperties` para `monex.entra.*`, `monex.wso2.*`, `monex.registry.*`; los valores sensibles **no** se resuelven desde properties: se inyectan desde **OpenShift Secrets** montados como volúmenes/archivos de secreto y leídos por `OpenShiftSecretsConfig` (RNF-001, DEC-004). Si un secreto obligatorio falta, el arranque **falla rápido** con mensaje explícito, sin valor por defecto inseguro.
4. **Validación de configuración**: al inicio se valida la presencia de issuer, JWKS del tenant, URLs de Authorization/Token de Entra ID, endpoints SAML/OIDC de WSO2, `client_id`/`client_secret` por defecto, y credenciales de la base de datos; las URIs de retorno registradas se contrastan contra la allowlist de `application_id` (CB-06).
5. **Migraciones de esquema**: Flyway aplica las migraciones de `database/` antes de aceptar tráfico (SUG-002); `spring.jpa.hibernate.ddl-auto=validate` — el esquema nunca lo crea Hibernate.
6. **Registro de métricas**: Actuator expone `/actuator/health`, `/actuator/prometheus` y `/actuator/info`; Micrometer registra latencia por endpoint y por salto a IdP.
7. **Estado de las dependencias externas**: el arranque no falla si WSO2 o Entra ID están inaccesibles (se registran como `DOWN`/`UP` en el health check y el flujo falla de forma controlada con CB-07/CB-08); sí falla si la base de datos o el catálogo no están disponibles.
8. **Red de arranque**: los pods se registran en OpenShift con `readinessProbe` en `/actuator/health/readiness` y `livenessProbe` en `/actuator/health/liveness`; con múltiples réplicas y `PodDisruptionBudget` (RNF-005).

## 5. Comandos

> **Derivado.** El documento no lista scripts. Los comandos son los del stack Spring Boot 3.3.5 y deben estar disponibles sin pasos manuales adicionales. Cada uno es ejecutable desde la raíz del repositorio.

| Comando | Descripción | Flags relevantes |
|---|---|---|
| `./mvnw clean verify` | Build completo: compilación, pruebas unitarias e integración, validación de estilo | `-Pskip-it` (omite Testcontainers), `-DskipTests` |
| `./mvnw spring-boot:run` | Arranque local del microservicio | `-Dspring-boot.run.profiles=dev`, `-Dspring-boot.run.arguments=--server.port=8080` |
| `./mvnw test` | Solo pruebas unitarias y de integración (Testcontainers) | `-Dtest=RoutingRuleTest`, `-Dsurefire.failIfNoSpecifiedTests=false` |
| `./mvnw -Dtest=*IT test` | Pruebas de integración (requiere Docker para Testcontainers) | `-Dgroups=integration` |
| `./mvnw flyway:info` | Estado de las migraciones del esquema | `-Dflyway.url=…`, `-Dflyway.locations=filesystem:database` |
| `./mvnw dependency:tree` | Árbol de dependencias para auditar el stack §2 | `-Dincludes=org.springframework.boot` |
| `./mvnw spotless:check` | Verificación de estilo de código (§7) | `-Dspotless.check.skip=false` |
| `./mvnw -Pcoverage verify` | Pruebas + reporte de cobertura (Jacoco) | `-Djacoco.minimum=0.80` (ver §6) |
| `npm ci && npm run build` | Build de `auth-admin-ui` y `auth-consumer` (Angular) | `--configuration production` |
| `npm run test` | Pruebas unitarias de front (Vitest) | `--coverage` |
| `npm run e2e` | Pruebas E2E (Playwright) contra un ambiente DEV/QA | `--env=qa`, `--grep=@externos` |
| `./deploy/verify-axtel-connectivity.sh` | Valida conectividad ARO–Axtel–WSO2 (CS-11, NOTE-002) | `--timeout-ms 5000`, `--endpoint https://wso2.axtel.internal` |
| `oc -n authenticator get deploy,route,networkpolicy` | Inspección de la superficie expuesta en ARO | `-o wide` |

> Ningún comando anterior despliega en DEV/QA/PROD: la ejecución de los despliegues por ambiente es responsabilidad de Monex (§4.7 Out of Scope).

## 6. Estrategia de pruebas

**Frameworks** `[derivado]`: JUnit 5 (Mockito, AssertJ) para unitarias e integración; Testcontainers (PostgreSQL) para persistencia; WireMock para simular Entra ID y WSO2; Playwright para E2E de front; k6 `[derivado]` para pruebas de estrés y rendimiento (§4.2).

**Ubicación lógica**:
- `auth-service/src/test/java/...` — unitarias e integración, en el mismo módulo y con el mismo nombre de clase que la clase de producción.
- `auth-service/src/test/java/.../it/` — integración con Testcontainers/WireMock, etiquetadas `@Tag("integration")`.
- `tests/e2e/` — E2E de navegador (Playwright) y de rendimiento (k6).
- `auth-admin-ui/src/**/*.spec.ts`, `auth-consumer/src/**/*.spec.ts` — unitarias de front (Vitest).

**Metodología por capa**:

| Capa | Método | Qué se prueba | Requisito cubierto |
|---|---|---|---|
| Dominio puro (`token/model`, `routing`, `common/dto`) | Unitarias, sin Spring | Regla de enrutamiento por `application_id`, normalización de claims, mapeo de errores | RF-001, RF-004, RN-DR-001/002/006 |
| Adaptadores de IdP (`entra/`, `wso2/`) | Unitarias con mocks + integración con WireMock | Serialización SAML 2.0, flujo Client Credentials, lectura PKCS12, redirección MFA nativa | RF-002, RF-006, RF-007 |
| Seguridad (tokens) | Unitarias + integración | Verificación de firma, expiración, `iss`/`aud`/`exp`/`nbf`, rechazo de claims alterados, token expirado | RF-003, CB-05 |
| Persistencia (`registry`, `audit`) | Integración con Testcontainers (PostgreSQL) | CRUD del catálogo, alta/actualización versionada, escritura de auditoría y cola de reintento | RF-005, RF-008, SUG-002, CB-11 |
| API HTTP (`web`) | Integración (`@WebMvcTest` / `MockMvc`) | Contrato de endpoints, códigos de error, aplicación no registrada/inactiva, RBAC de `auth-admin-ui` | RF-001, CB-01, CB-02, CB-12 |
| E2E | Playwright + k6 | Flujo interno (redirección a Entra + MFA), flujo externo (microfront WSO2), latencia y carga | CS-04, CS-05, RNF-006 |
| Seguridad | Escaneo de dependencias (OWASP Dependency-Check `[derivado]`) + SAST | Sin CVEs críticos/altos sin remediar (§4.2, entregable 5) | RNF-001, CS-06 |

**Expectativas numéricas de cobertura** `[derivado]`: cobertura de líneas ≥ 80 % y de ramas ≥ 70 % en `auth-service` (umbral aplicado por `-Djacoco.minimum=0.80`); 100 % de cobertura de rama en `token/`, `routing/` y `common/error` (código de seguridad y de decisión de enrutamiento); 100 % de los RF-001..RF-008 con al menos una prueba (CS-03); 0 hallazgos de severidad alta o crítica sin remediar (CS-06).

## 7. Estilo de código

**Plantilla de convenciones sintácticas** (extracto representativo de la implementación objetivo; la forma exacta la fija el formateador de §7.1):

```java
package com.monex.auth.routing;

import com.monex.auth.common.context.RequestContext;
import com.monex.auth.registry.ApplicationEntity;
import com.monex.auth.registry.ApplicationRepository;
import com.monex.auth.token.TokenIssuer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthenticationRouter {

    private final ApplicationRepository applications;
    private final TokenIssuer tokenIssuer;

    public AuthenticationRouter(ApplicationRepository applications, TokenIssuer tokenIssuer) {
        this.applications = applications;
        this.tokenIssuer = tokenIssuer;
    }

    @Transactional(readOnly = true)
    public RoutingDecision route(RequestContext context) {
        Optional<ApplicationEntity> application = applications.findActiveByApplicationId(context.applicationId());
        if (application.isEmpty()) {
            throw new RoutingException(RoutingError.APPLICATION_NOT_REGISTERED, context.applicationId());
        }
        return RoutingDecision.forChannel(application.get().getAuthenticationChannel(), application.get());
    }

    public IssuedToken issue(RequestContext context, RoutingDecision decision) {
        return tokenIssuer.issue(decision.normalizedClaims(), context.applicationId());
    }
}
```

Convenciones observables en el extracto y obligatorias en todo el código:

- **Inyección por constructor**, campos `final`, sin `@Autowired` por campo.
- **Records** para DTOs y modelos inmutables; `Optional` en retornos de repositorio; nada de `null` en retornos públicos.
- Excepciones de dominio propias (`RoutingException`, `AuditUnavailableException`) con **código de error estable**; mapeo a HTTP en `GlobalExceptionHandler`, nunca en el controlador.
- Nombres en inglés, identificadores de dominio tal como aparecen en el documento (`application_id` → `applicationId`).
- `var` **no** se usa; `Optional` sí; streams solo en transformaciones, sin efectos.
- Todo método público que toca un IdP o la base de datos registra su **id de correlación** (`context.correlationId()`).
- Sin `System.out`; logging por SLF4J con parámetros (`log.info("auth_ok app={} corr={}", appId, corrId)`), nunca concatenando.
- Comentarios solo para el *por qué*; el *qué* se lee en el código.

### 7.1 Formateo y static analysis

- **Spotless** con formatter `eclipse` + import order `com, org, java` + wildcard imports deshabilitados + línea máxima 120 (config `[derivado]`).
- **Checkstyle** `[derivado]`: sin métodos mayores a 50 líneas, sin ciclomático > 10, sin campos mutables públicos.
- **ErrorProne** vía `-Xplugin` del compilador `[derivado, previsto]`: nulos y contratos verificados en compilación; **no activado** en la plantilla de F0.
- Errores de formato **bloquean el build** (se ejecutan en `validate`).
- **OWASP dependency-check** `[derivado]` (change CHG-20261211-001): corre fuera del build con `-Psecurity-scan` — la descarga del NVD rompería `./mvnw clean verify` sin `NVD_API_KEY` — y falla ante hallazgos con CVSS ≥ 7; las supresiones se documentan con fecha de vigencia en `config/dependency-check/suppressions.xml`.

## 8. Flujo de Git

> **Derivado.** El documento exige "código fuente completo ... depositado en los repositorios oficiales de Monex" y "accesos a los repositorios Git institucionales" (§4.3, §5.2), pero no define convenciones.

| Aspecto | Regla `[derivado]` |
|---|---|
| Ramas | `main` (protegida, siempre desplegable), `develop` (integración), `feature/<RF-xxx>-<slug>` (una por requisito/cambio), `release/<yyyy-mm>` para cortes de ambiente. Ramas cortas de más de 3 días se fusionan a `develop`. |
| Commits | Convencion commits: `feat(auth): enrutamiento por application_id (RF-001)`, `fix(wso2): validar audiencia del assertion SAML (RF-007)`, `test(audit): cola de reintento ante indisponibilidad (CB-11)`, `chore(deps): spring boot 3.3.5`. El id RF/RNF o el caso de borde va **siempre** en el mensaje. |
| Pull request | Toda rama feature abre PR contra `develop`. Requisitos: al menos 1 revisor del equipo de Monex (arquitectura o seguridad) para cambios en `entra/`, `wso2/`, `token/`, `audit/` o `registry/`; build verde (`./mvnw clean verify` + `npm ci && npm run test`); cobertura ≥ umbrales de §6; escaneo de dependencias sin hallazgos altos/críticos; descripción del PR con RF/RNF cubiertos y casos de borde verificados; evidencia de los 5 entregables de §4.3 cuando aplica. |
| Commits firmados | Firma digital de los commits del equipo (requisito de trazabilidad de Monex) `[derivado]`. |
| Ramas protegidas | `main` y `develop` requieren PR aprobado y build verde; sin push directo. |
| Versionado | Versionado semántico por módulo; tags `v{major}.{minor}.{patch}` en los cortes de entrega de Fase 1. |

## 9. Boundaries (límites y fronteras operativas)

### 9.1 Lo que el agente puede alterar

- Código fuente de `auth-service`, `auth-admin-ui`, `auth-consumer`, migraciones nuevas en `database/`, manifiestos en `deploy/`, tests y documentación técnica.
- Configuración **de ambiente** parametrizada (valores por ambiente en `application-<perfil>.yml` sin secretos).
- DTOs y contratos públicos **dentro** del namespace de autenticación.

### 9.2 Lo que requiere "Ask first"

- Cambiar el stack de §2 (versiones, framework, agregación de dependencias).
- Modificar el esquema de la Base de Datos Interna (migraciones que alteren columnas existentes) o su motor (OQ-003).
- Cambiar el destino, formato o retención del registro de auditoría (OQ-006).
- Habilitar o modificar rutas en el WAF App Gateway / WAF Radware, NetworkPolicies o Ingress del namespace.
- Promover un `SUG-xxx` a requisito, o ampliar el alcance hacia §4.7.

### 9.3 Lo que está prohibido ("Never")

- Versionar secretos, llaves privadas (incl. PKCS12), contraseñas, cadenas de conexión o `.env` con valores reales; los archivos `.pkcs12` no se commitean (solo referencias en `deploy/`).
- Exponer el namespace `authenticator` o WSO2 a internet; agregar rutas no autorizadas al WAF.
- Conectar la aplicación a Entra ID/WSO2 desde fuera del clúster ARO (RNF-002).
- Implementar pantallas propias de login/MFA para el flujo de Entra ID, portales de usuario final o formularios fuera de `auth-consumer`.
- Tocar WSO2 (configuración, versión, mantenimiento), los directorios de identidad, MFA, usuarios, contraseñas, grupos o roles corporativos.
- Modificar código de aplicaciones legadas en Exalogic u OC3.
- Integrar CyberArk en Fase 1.
- Ejecutar despliegues en DEV/QA/PROD ni la habilitación de infraestructura de ARO (§4.7).
- Editar a mano `user_stories`, `traceability` y `changes_index` de `project-spec.json`.

## 10. Esquema de datos

> **Derivado / propuesto.** El documento describe la Base de Datos Interna de Aplicaciones como una "matriz de aplicaciones autorizadas" que asocia el `application_id` con "sus respectivas llaves, secretos, URIs de retorno y canal de autenticación" (§2) y su "modelo relacional" es actividad de Monex (§3.1). El DDL siguiente es **propuesto**, no un requisito; el motor queda en OQ-003 (PostgreSQL 16 `[derivado]`). Los valores sensibles **no** se almacenan en claro: se guarda la *referencia* al secreto de OpenShift (RNF-001, DEC-004).

### 10.1 `registry_application` — catálogo de aplicaciones autorizadas

| Columna | Tipo | Restricción | Notas |
|---|---|---|---|
| `id` | `bigserial` | PK | |
| `application_id` | `varchar(64)` | NOT NULL, UNIQUE | Identificador que consume la app cliente; clave de enrutamiento (RF-001). |
| `display_name` | `varchar(128)` | NOT NULL | Nombre visible en `auth-admin-ui`. |
| `authentication_channel` | `varchar(16)` | NOT NULL, CHECK IN (`ENTRA_ID`,`WSO2`) | Canal único por aplicación (RN-DR-002). |
| `status` | `varchar(16)` | NOT NULL, CHECK IN (`ACTIVE`,`INACTIVE`) | `INACTIVE` → rechazo controlado (CB-02). |
| `client_id` | `varchar(128)` | NOT NULL | Client ID del(IdP para la app. |
| `credential_secret_ref` | `varchar(256)` | NOT NULL | **Referencia** al secreto en OpenShift (client secret / keystore PKCS12). |
| `redirect_uris` | `text[]` | NOT NULL, no vacío | Allowlist de URIs de retorno; se valida contra la solicitud (CB-06). |
| `allowed_audiences` | `text[]` | NOT NULL | Audiencias válidas del token normalizado (RF-003). |
| `token_ttl_seconds` | `int` | NOT NULL, DEFAULT 900 | Vigencia del JWT emitido (RF-004). |
| `created_at` / `updated_at` | `timestamptz` | NOT NULL | |
| `created_by` / `updated_by` | `varchar(128)` | NOT NULL | Claims/UPN de Entra ID del operador (RN-DR-012). |
| `version` | `int` | NOT NULL, DEFAULT 1 | Versionado optimista y trazabilidad de cambios (SUG-002). |

Índices: `UNIQUE (application_id)`, `INDEX (authentication_channel, status)`.

### 10.2 `registry_application_history` — versionado del catálogo `[derivado]`

| Columna | Tipo | Restricción | Notas |
|---|---|---|---|
| `id` | `bigserial` | PK | |
| `application_id` | `varchar(64)` | NOT NULL, FK → `registry_application(application_id)` | |
| `snapshot` | `jsonb` | NOT NULL | Estado anterior (sin valores de secreto; solo referencias). |
| `changed_at` | `timestamptz` | NOT NULL | |
| `changed_by` | `varchar(128)` | NOT NULL | |

Índice: `INDEX (application_id, changed_at DESC)`.

### 10.3 `audit_event` — registro centralizado de eventos (RF-005)

| Columna | Tipo | Restricción | Notas |
|---|---|---|---|
| `id` | `bigserial` | PK | |
| `occurred_at` | `timestamptz` | NOT NULL, DEFAULT now() | Índice por tiempo para retención/rotación (SUG-003). |
| `correlation_id` | `uuid` | NOT NULL | Trazabilidad extremo a extremo. |
| `application_id` | `varchar(64)` | NULL | `NULL` cuando la aplicación no existe (CB-01). |
| `channel` | `varchar(16)` | NULL | `ENTRA_ID` / `WSO2` / `UNKNOWN`. |
| `outcome` | `varchar(32)` | NOT NULL | `SUCCESS`, `INVALID_CREDENTIALS`, `APP_NOT_REGISTERED`, `APP_INACTIVE`, `TOKEN_INVALID`, `PROVIDER_UNAVAILABLE`, `ACCESS_DENIED`. |
| `failure_reason` | `varchar(256)` | NULL | Motivo (`APP_INACTIVE`, `SIGNATURE_MISMATCH`…), **sin datos sensibles**. |
| `subject_ref` | `varchar(128)` | NULL | Referencia al sujeto/identificador; **nunca** la contraseña ni el token completo. |
| `client_ip` | `inet` | NULL | Origen de la llamada (dato de auditoría). |
| `duration_ms` | `int` | NULL | Duración del intento (mide RNF-006 sin contar latencia de IdP). |
| `metadata` | `jsonb` | NULL | Contexto adicional **no sensible**. |

Índices: `INDEX (occurred_at DESC)`, `INDEX (application_id, occurred_at DESC)`, `INDEX (outcome, occurred_at DESC)`.

### 10.4 Estrategia de persistencia

- PostgreSQL 16 `[derivado]` (OQ-003), un esquema por módulo (`registry`, `audit`) dentro de la base del namespace `authenticator`.
- Migraciones **versionadas** con Flyway (`database/V1__…sql`); el esquema nunca lo crea Hibernate (`ddl-auto=validate`).
- Escrituras de auditoría: `REQUIRES_NEW` para no revertir la transacción de negocio ante un fallo de auditoría, más cola local persistida para reintento (CB-11).
- **No** se almacenan contraseñas, tokens completos ni valores de secretos: solo referencias y metadatos no sensibles (RNF-001).
- Retención: ≥ 12 meses `[derivado]` con rotación de particiones por mes (SUG-003, OQ-006).

## 11. Observabilidad

| Elemento | Definición |
|---|---|
| Health check | `GET /actuator/health` → `{"status":"UP"}`; desglosado en `readiness` (base de datos + catálogo + Flyway al día) y `liveness` (proceso). La conectividad con WSO2/Entra se reporta en un componente `externalProviders` **no** determinante del readiness (CB-07/CB-08). |
| Métricas | `GET /actuator/prometheus`. series mínimas: `auth_requests_total{channel,outcome}`, `auth_duration_seconds` (histograma, p95/p99 de la fachada — RNF-006, umbral de alerta en 150 ms), `auth_provider_duration_seconds{provider}`, `auth_token_issued_total`, `auth_token_verified_total{result}`, `audit_events_total{outcome}`, `audit_backlog_size`. |
| Logs | JSON estructurado con `correlation_id`, `application_id`, `channel`, `outcome`. **Nunca** se loguean contraseñas, tokens completos, secretos ni contenido de assertions SAML. Retención y reenvío: destino por definir (OQ-006). |
| Trazas | Propagación de `traceparent` en las llamadas a los IdP; el `correlation_id` viaja en la respuesta y en la cabecera de reintento. |
| Alertas | 5xx de la fachada > 1 % en 5 min; p95 de la fachada > 150 ms; `audit_backlog_size` > 0 sostenido; disponibilidad de `externalProviders` < 90 %; uso de CPU/memoria sostenidos sobre el 80 % del request. |

## 12. Algoritmos y reglas clave

### 12.1 Enrutamiento inteligente (RF-001, RN-DR-001/002)

```
route(application_id, request):
  1. Validar presencia y formato de application_id            → si falta: 400 APPLICATION_ID_REQUIRED (CB-01)
  2. Buscar en registry_application por application_id
       - no existe              → 401 APPLICATION_NOT_REGISTERED + audit(APP_NOT_REGISTERED)   (CB-01)
       - status != ACTIVE       → 403 APPLICATION_INACTIVE     + audit(APP_INACTIVE)          (CB-02)
  3. Validar la URI de retorno contra redirect_uris            → no autorizada: 400 INVALID_REDIRECT_URI + audit (CB-06)
  4. authentication_channel == ENTRA_ID → IdentityProvider = entra-id-auth (redirección nativa + MFA)  (RF-006)
     authentication_channel == WSO2     → IdentityProvider = wso2-auth   (SAML/CC/PKCS12/OIDC vía Axtel) (RF-007)
     otro valor (dato corrupto)         → 500 CONFIGURATION_ERROR + audit  (CB-10)
  5. Resolver credenciales del cliente desde OpenShift Secret por credential_secret_ref; ausente → 401 CLIENT_AUTH_FAILED (CB-10)
```

El canal se decide **solo** por el catálogo; nunca se infiere del usuario, del origen de la llamada ni se hace failover entre proveedores.

### 12.2 Flujo interno — Entra ID con MFA nativo (RF-006, DEC-002)

```
1. auth-consumer redirige el navegador a la fachada → GET /api/v1/auth/{application_id}/login
2. auth genera state + nonce (PKCE) y responde 302 a la pantalla nativa de Entra ID
3. El usuario se autentica y completa el MFA **en Microsoft** (nunca en pantallas propias)
4. Microsoft redirige a /api/v1/auth/{application_id}/callback?code=…&state=…
5. auth valida state, intercambia el code por tokens (server-side) y verifica el id_token
   (firma JWK de Entra, iss, aud, exp, nbf)                                            (RF-003)
6. EntraTokenMapper normaliza los claims al modelo canónico
7. TokenIssuer emite el JWT normalizado firmado para la application_id (aud = allowed_audiences) (RF-004)
8. Se registra el evento de auditoría y se responde 302 al redirect_uri autorizado con el token
```

No se desarrolla ninguna pantalla de credenciales ni de MFA para este flujo (§4.7).

### 12.3 Flujo externo — WSO2 vía Axtel (RF-007, RF-002, RNF-002)

```
1. El microfront de login (desplegado en el namespace del aplicativo cliente) captura usuario/contraseña
2. auth-consumer invoca la API interna de auth por comunicación interna o microfront (no por internet)
3. auth resuelve el proveedor WSO2 y autentica vía:
     - SAML 2.0  : genera AuthnRequest, valida la Assertion (firma, destino, audience, tiempo, InResponseTo)
     - Client Credentials / PKCS12 : firma con el keystore de la aplicación
     - OIDC       : code flow contra el endpoint WSO2
4. La conexión sale del clúster ARO por el enlace privado Axtel; WSO2 nunca se expone a internet (RNF-002)
5. Wso2TokenMapper normaliza los claims y TokenIssuer emite el JWT para la application_id  (RF-004)
6. Se registra el evento de auditoría y se devuelve el token al consumidor
```

Timeout, reintento acotado y circuit breaker por destino WSO2; nunca se agotan reintentos dentro del presupuesto de 150 ms de la fachada (RNF-006, CB-07).

### 12.4 Verificación de tokens (RF-003)

```
verify(token, application_id):
  1. Parsear sin confiar en el header:alg (se fija el algoritmo esperado por configuración)
  2. Verificar la firma con la clave pública de Monex (JWKS propio o clave pública del par de la app)  → firma inválida: 401 + audit(TOKEN_INVALID)
  3. Verificar exp/nbf/iat con tolerancia de reloj acotada (skew ≤ 60 s)
  4. Verificar iss (emisor de Monex) y aud ⊆ allowed_audiences de la application_id
  5. Verificar presencia y tipo de los claims canónicos requeridos por la aplicación
  6. Devolver los claims verificados; jamás devolver claims sin verificar
```

### 12.5 Emisión y normalización de tokens (RF-004)

- Claims canónicos mínimos: `sub`, `iss`, `aud`, `exp`, `iat`, `jti`, `name`, `email`, `upn`/`preferred_username`, `roles[]`, `amr[]` (m MFA), `auth_channel`, `application_id`, `correlation_id`.
- Normalización: los claims de Entra ID y de WSO2 se traducen al modelo canónico; los claims específicos del proveedor que no tienen equivalente se omiten (no se filtran al cliente salvo los requeridos por la app, que se declaran en el catálogo `[derivado]`).
- Firma RS256 `[derivado]`, clave privada en OpenShift Secrets, clave pública publicada para verificación; rotación de claves con `kid` en el header y ventana de convivencia de la clave anterior.
- `jti` único por token (UUID v4) para trazabilidad y detección de reuso.
- TTL por defecto 900 s, acotado por `token_ttl_seconds` del catálogo; nunca emitir tokens sin `exp`.

### 12.6 Registro de auditoría (RF-005)

```
audit(event):
  1. Construir el evento con correlation_id, application_id, channel, outcome, duration_ms
  2. Sanitizar: sin credenciales, sin tokens, sin secretos (solo referencias)         (RNF-001)
  3. Escribir en audit_event con REQUIRES_NEW; si falla, encolar localmente y reintentar    (CB-11)
  4. Nunca descartar un evento de forma silenciosa
```

### 12.7 Administración del catálogo (`auth-admin-ui`, RF-005, RN-DR-012)

```
1. El operador entra a auth-admin-ui → se autentica con Entra ID (flujo nativo, §12.2)
2. Se exige al menos un claim/rol de administración configurado por ambiente
3. Cada alta o actualización valida: application_id único, canal válido, redirect_uris no vacías y no ambiguas,
   credenciales existentes en OpenShift Secrets, audiences no vacías
4. Se escribe registry_application y registry_application_history (SUG-002)
5. Se registra el evento de auditoría con el operador y los campos modificados (sin valores de secreto)
```

## 13. Datos de referencia verbatim

> Valores tomados textualmente del documento; no se reinterpretan.

| Dato | Valor verbatim | Fuente |
|---|---|---|
| Plataforma de despliegue | "plataforma Azure Red Hat OpenShift (ARO)" | §1 |
| Namespace | "namespace dedicado llamado authenticator" | §2 |
| Componentes del namespace | "Microservicio Gestor (auth)", "Módulo de Identidad Interna (entra-id-auth)", "Módulo de Identidad Externa (wso2-auth)", "Base de Datos Interna de Aplicaciones", "Módulo de Administración UI (auth-admin-ui)" | §2 |
| Componente consumidor | "la librería cliente auth-consumer integrará un Microfront de Login Desacoplado (o consumo directo por APIs)" | §1 |
| Protocolos WSO2 | "protocolos (SAML 2.0, Client Credentials, PKCS12, OIDC)" | §2 |
| Conectividad WSO2 | "a través del enlace privado Axtel" | §1, §2 |
| WAF | "WAF Radware" (perimetral) y "WAF App Gateway" (Azure) | §2 |
| Secretos | "Secretos de OpenShift (OpenShift Secrets) dentro del namespace authenticator" | §2 |
| Perímetro | "El namespace authenticator no se expondrá públicamente" | RNF-003 (§4.5) |
| Latencia | "El tiempo de respuesta propio de la fachada auth será inferior a 150 milisegundos (excluyendo latencia de IdPs externos)." | RNF-006 (§4.5) |
| Alta disponibilidad | "múltiples réplicas de pods" | §3.2 |
| Ambientes | "Desarrollo (DEV)", "Pruebas e Integración (UAT/QA)", "Producción (PROD)" | §3.2 |
| Namespaces piloto | "banca, fx, trader, fx-admin" | §3.1 |
| Componentes del centro de datos local | "WSO2, Exalogic y OC3" | Anexo A (§9) |
| Entregables de Fase 1 | 5 entregables (§4.3) | §4.3 |
| Cronograma | "6 semanas de trabajo continuo" | §4.6 |
| Equipos | "Equipos con la imagen corporativa de Monex (o acceso remoto equivalente)" | §5.2 |

## 14. Decisiones

| Id | Decisión | Fuente |
|---|---|---|
| DEC-001 | Microservicio fachada único (`auth`) con enrutamiento inteligente por `application_id`. | doc §1, §2 |
| DEC-002 | Internos por redirección a pantallas nativas de Entra ID (MFA de Microsoft), sin pantallas propias. | doc §1, §2 |
| DEC-003 | WSO2 on-premise, aislado, accesible solo por Axtel; protocolos SAML 2.0, Client Credentials, PKCS12, OIDC. | doc §2, RNF-002 |
| DEC-004 | Secretos en OpenShift Secrets; CyberArk en etapa posterior. | doc §2, §4.7 |
| DEC-005 | Catálogo de aplicaciones centralizado en la Base de Datos Interna, no en los frontends cliente. | doc §2 |
| DEC-006 | `auth-consumer` con microfront desacoplado **o** consumo directo por APIs; redirección transparente para Entra ID. | doc §2 |
| DEC-007 | Implementación en Spring Boot (Java); versiones exactas propuestas `[derivado]` (OQ-002). | instrucción del equipo + doc §2/§3.1 |
| DEC-008 | Exposición en dos capas: WAF Radware + WAF App Gateway; namespace no público. | doc §2, RNF-003/RNF-004 |
| DEC-009 | Alcance de Fase 1 delimitado; infraestructura y despliegues a cargo de Monex. | doc §4.1, §4.2, §4.7 |
| DEC-010 | Cuatro etapas de implementación (infraestructura, núcleo + admin, consumidor, calidad y producción). | doc §3.1 |

**Preguntas abiertas que bloquean decisiones de esta arquitectura**: OQ-001 (identificador de requisito no reconciliado en §8), OQ-002 (versiones del stack), OQ-003 (motor de la Base de Datos Interna), OQ-004 (stack de front), OQ-005 (design system), OQ-006 (destino y retención de auditoría), OQ-007 (límite de la revalidación de sesión).

## 15. Contrato de API

> **Derivado.** El documento exige "exposición de endpoints y APIs internas estandarizadas" (RF-001) pero no define el contrato. Propuesta sujeta a confirmación; los identificadores son estables y se versionan en la ruta (`/api/v1`).

### 15.1 Convenciones

- Prefijo interno `/api/v1`; base del namespace no expuesta a internet (RNF-003).
- Autenticación del cliente: **mTLS de servicio** entre namespaces + credencial de aplicación (`client_secret` o PKCS12) resuelta desde OpenShift Secrets. Endpoints de `auth-admin-ui` exigen además token de Entra ID con rol/claim de administrador (RN-DR-012).
- Cabecera obligatoria `X-Correlation-Id` (UUID, generado por `auth-consumer` si no viene); se devuelve en la respuesta.
- `Content-Type: application/json`; errores en el sobre común de §15.5.
- Idempotencia en las operaciones de lectura; las de escritura del catálogo requieren el claim de administrador.

### 15.2 Autenticación (fachada)

| Método | Ruta | Descripción | Requisito |
|---|---|---|---|
| GET | `/api/v1/auth/{application_id}/login` | Inicia el flujo: redirige (302) a Entra ID o invoca el login de WSO2 según el canal del catálogo. | RF-001, RF-006, RF-007 |
| POST | `/api/v1/auth/{application_id}/login` | Login directo con credenciales (flujo WSO2 / microfront). Devuelve el token normalizado. | RF-007, RF-008 |
| GET | `/api/v1/auth/{application_id}/callback` | Callback del IdP (code + state). Valida `state`, intercambia el código y emite el token. | RF-006, RF-004 |
| POST | `/api/v1/auth/{application_id}/token` | Intercambio/renovación de token por código de autorización o refresh token del catálogo. | RF-004 |
| POST | `/api/v1/auth/introspect` | Verificación de un token emitido (firma, vigencia, claims) para la aplicación que lo presenta. | RF-003, SUG-001 |
| POST | `/api/v1/auth/{application_id}/logout` | Revocación del `jti` del token en la lista de revocación y evento de auditoría. | RF-005 |

### 15.3 Administración del catálogo (`auth-admin-ui`)

| Método | Ruta | Descripción | Requisito |
|---|---|---|---|
| GET | `/api/v1/admin/applications` | Lista paginada del catálogo (sin valores de secreto). | RF-005, RF-008 |
| POST | `/api/v1/admin/applications` | Alta de aplicación (valida reglas del catálogo, §12.7). | RF-001, RF-005 |
| GET | `/api/v1/admin/applications/{application_id}` | Detalle de una aplicación. | RF-005 |
| PUT | `/api/v1/admin/applications/{application_id}` | Actualización de parámetros; deja historial versionado. | RF-005, SUG-002 |
| PATCH | `/api/v1/admin/applications/{application_id}/status` | Activación/desactivación (`ACTIVE`/`INACTIVE`). | RF-001, CB-02 |
| GET | `/api/v1/admin/applications/{application_id}/history` | Historial de cambios (versionado). | SUG-002 |
| GET | `/api/v1/admin/audit-events` | Consulta del registro de auditoría (filtros por aplicación, canal, outcome y fecha). | RF-005 |

### 15.4 Sobre de respuesta de autenticación

```json
{
  "access_token": "<JWT normalizado>",
  "token_type": "Bearer",
  "expires_in": 900,
  "scope": "openid profile",
  "application_id": "banca-personas",
  "auth_channel": "WSO2",
  "correlation_id": "0f4b1c8e-9a1e-4a3d-9b2c-7f0d2e5a1b33"
}
```

### 15.5 Sobre de error

```json
{
  "error": "APPLICATION_NOT_REGISTERED",
  "error_description": "La aplicación solicitada no está habilitada para autenticación.",
  "correlation_id": "0f4b1c8e-9a1e-4a3d-9b2c-7f0d2e5a1b33",
  "timestamp": "2026-09-12T18:00:00Z"
}
```

Códigos de error estables: `APPLICATION_ID_REQUIRED`, `APPLICATION_NOT_REGISTERED`, `APPLICATION_INACTIVE`, `INVALID_REDIRECT_URI`, `INVALID_CREDENTIALS`, `TOKEN_INVALID`, `TOKEN_EXPIRED`, `CLIENT_AUTH_FAILED`, `PROVIDER_UNAVAILABLE`, `ACCESS_DENIED`, `VALIDATION_ERROR`, `INTERNAL_ERROR`. La descripción nunca revela la existencia de una aplicación, credenciales válidas ni detalles de red (CB-01, CB-03, CB-07).

### 15.6 API pública de `auth-consumer`

```ts
export interface AuthConsumerClient {
  login(options: LoginOptions): Promise<AuthSession>;      // redirección transparente (Entra) o login (WSO2)
  logout(applicationId: string): Promise<void>;
  introspect(token: string, applicationId: string): Promise<TokenIntrospection>;
  getSession(): AuthSession | null;
  revalidateSession(): Promise<boolean>;                     // pendiente de OQ-007
}
```

```java
public interface AuthConsumerClient {
    AuthSession login(LoginOptions options);
    void logout(String applicationId);
    TokenIntrospection introspect(String token, String applicationId);
}
```

## 16. Contenedores y despliegue

| Elemento | Definición |
|---|---|
| Imagen | OpenJDK 21 (JRE) como base, build multi-stage con Maven Wrapper; imagen final sin shell, usuario no root, tamaño objetivo < 300 MB `[derivado]`. |
| Artefactos | `auth-service` (JAR), `auth-admin-ui` (bundle estático servido por nginx dentro del pod o por el route), `auth-consumer` (npm package + bundle de microfront federado). |
| Plataforma | OpenShift 4.15.x, namespace `authenticator` (creado y endurecido por Monex — §4.7). |
| Scaling | Mínimo 2 réplicas en PROD con `PodDisruptionBudget` y `requests/limits` de CPU y memoria; HPA por CPU `[derivado]`. |
| Exposición | Route/ingress interno; únicamente rutas autorizadas por el WAF App Gateway (RNF-004). **No** se expone el namespace a internet (RNF-003). |
| Red | NetworkPolicies: solo el WAF App Gateway y los namespaces de apps cliente (`banca`, `fx`, `trader`, `fx-admin`) pueden alcanzar `auth`; solo `auth` alcanza WSO2 por Axtel (RNF-002). Egress hacia internet restringido a los endpoints de Entra ID. |
| Secretos | OpenShift Secrets montados como archivos/secretos de entorno; **no** se escriben en el filesystem de la imagen ni en logs (RNF-001). |
| Migraciones | Job de init o paso de pipeline antes del rollout (Flyway); nunca dos versiones concurrentes. |
| Ambientes | DEV / UAT/QA / PROD con parametrización completa (§3.2); los despliegues los ejecuta Monex (§4.7). |
| Observabilidad | Contenedor con métricas en `/actuator/prometheus` y health checks separados. |
| Rollback | Rollback a la versión anterior del Deployment; las migraciones de esquema son compatibles hacia atrás durante el rollout `[derivado]`. |

## 17. Autenticación y autorización

**Aplica.** El módulo es, por definición, la plataforma de autenticación de Monex.

| Control | Definición | Requisito |
|---|---|---|
| Autenticación del usuario interno | Redirección a las pantallas nativas de Microsoft Entra ID, con MFA nativo de Microsoft. | RF-006, DEC-002 |
| Autenticación del usuario externo | Credenciales capturadas en el microfront estándar y validadas por WSO2 vía enlace privado Axtel. | RF-007, RF-008 |
| Autorización del cliente (servicio a servicio) | mTLS entre namespaces + credencial por `application_id` (client secret o PKCS12) resuelta desde OpenShift Secrets. | RF-001, RNF-001 |
| Autorización de `auth-admin-ui` | Roles/claims de usuario en Microsoft Entra ID; sin rol → `ACCESS_DENIED` y evento de auditoría. | RN-DR-012, §2 |
| Autorización del token | Verificación de firma, `exp`/`nbf`, `iss`, `aud` contra `allowed_audiences` y claims requeridos. | RF-003 |
| Aislamiento | WSO2 y el namespace `authenticator` no expuestos a internet; rutas autorizadas en el WAF. | RNF-002, RNF-003, RNF-004 |
| Gestión de contraseñas | Fuera de alcance: el módulo no almacena ni restablece contraseñas de usuarios. | §4.7 |
| MFA | Solo el MFA nativo de Entra ID; no se implementa MFA propio. | §4.7 |
