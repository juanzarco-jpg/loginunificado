# Design - CHG-20261211-001

## 1. Contexto y punto de partida

El repositorio está **vacío de código**: no existe `pom.xml`, ni directorio `auth-service/`, ni `database/`, ni `deploy/`, ni `docs/`. El único contenido es `.devspace/` (specs, story, change), `assets/` (diagramas y PDF de la propuesta), `.agent/workflows/`, `skill/`, `README.md` y `.github/modernize/`.

Por tanto este design **define la estructura a crear**, tomando como fuente normativa:

- `specs/architecture` §2 (versiones exactas del stack), §3 (árbol del monorepo y regla de imports), §4 (bootstrap), §5 (comandos), §6 (estrategia de pruebas), §7 y §7.1 (estilo, Spotless/Checkstyle), §10 (esquema de datos), §11 (observabilidad), §14 (decisiones), §16 (contenedores).
- `specs/modules` §3 (M0 — Fundación: tipado global, validadores compartidos, conexiones centrales, reglas), §4 (contratos), §5 (detalle por módulo), §6 (fases y reglas de secuencia).
- `specs/product` §3.1 (In Scope), §7 (límites de autonomía del agente).
- `project-spec.json` → `agent_guidelines` (Always / Ask first / Never) y requisitos RF-001..RF-008, RNF-001..RNF-006.

## 2. Árbol de archivos a crear

Rutas relativas a la raíz del repositorio. Las marcadas **[existente]** ya están en el repo; todas las demás se crean en este change.

```
pom.xml                                                   [crear]  POM padre: BOM Spring Boot 3.3.5, dependencyManagement, pluginManagement, java 21
mvnw, mvnw.cmd, .mvn/wrapper/maven-wrapper.properties   [crear]  Maven Wrapper (§5: "./mvnw" sin pasos manuales)
.gitignore                                                [crear]  secrets, keystores *.pkcs12, .env, target/, node_modules/
.editorconfig                                            [crear]  estilo compartido con Spotless (eclipse, línea 120)
README.md                                                 [existente] actualizar con comandos de arranque

auth-service/
  pom.xml                                                 [crear]  módulo Spring Boot (dependencias §2.1)
  src/main/java/com/monex/auth/AuthApplication.java      [crear]  @SpringBootApplication (§4.1)
  src/main/java/com/monex/auth/config/SecurityConfig.java            [crear]  cadena de filtros + resource server (AC-05)
  src/main/java/com/monex/auth/config/EntraIdProperties.java         [crear]  @ConfigurationProperties("monex.entra")
  src/main/java/com/monex/auth/config/Wso2Properties.java            [crear]  @ConfigurationProperties("monex.wso2")
  src/main/java/com/monex/auth/config/RegistryProperties.java        [crear]  @ConfigurationProperties("monex.registry")
  src/main/java/com/monex/auth/config/TokenSigningProperties.java    [crear]  @ConfigurationProperties("monex.token.signing")
  src/main/java/com/monex/auth/config/AuditProperties.java           [crear]  @ConfigurationProperties("monex.audit")
  src/main/java/com/monex/auth/config/SecretsProperties.java         [crear]  @ConfigurationProperties("monex.secrets")
  src/main/java/com/monex/auth/config/OpenShiftSecretsConfig.java    [crear]  lectura de secretos montados (RNF-001)
  src/main/java/com/monex/auth/config/EnvironmentProfileValidator.java [crear] fail-fast si falta SPRING_PROFILES_ACTIVE (AC-07)
  src/main/java/com/monex/auth/common/dto/                            [crear]  DTOs base (records)
  src/main/java/com/monex/auth/common/error/ErrorCode.java           [crear]  enum de códigos estables (§15.5)
  src/main/java/com/monex/auth/common/error/ApiException.java        [crear]
  src/main/java/com/monex/auth/common/error/GlobalExceptionHandler.java [crear]
  src/main/java/com/monex/auth/common/context/RequestContext.java    [crear]  record (§3.1 modules)
  src/main/java/com/monex/auth/common/security/RequestContextFilter.java [crear] X-Correlation-Id (modules §3.4.4)
  src/main/java/com/monex/auth/common/security/PlaceholderSecretResolver.java [crear] lectura por secretRef/ruta
  src/main/java/com/monex/auth/common/validation/                    [crear]  ApplicationIdValidator, RedirectUriValidator, …
  src/main/java/com/monex/auth/routing/                             [crear]  IdentityProvider (interfaz, sin implementaciones)
  src/main/java/com/monex/auth/routing/AuthenticationChannel.java   [crear]  enum ENTRA_ID | WSO2
  src/main/java/com/monex/auth/routing/RoutingRule.java             [crear]  record
  src/main/java/com/monex/auth/entra/                               [crear]  adaptador vacío detrás de IdentityProvider (M2, F3)
  src/main/java/com/monex/auth/wso2/                                [crear]  adaptador vacío detrás de IdentityProvider (M3, F3)
  src/main/java/com/monex/auth/token/                               [crear]  contratos TokenService/IssuedToken (M4, F1)
  src/main/java/com/monex/auth/audit/                               [crear]  contratos AuditRecorder/AuditEvent (M5, F4)
  src/main/java/com/monex/auth/registry/                            [crear]  ApplicationEntity/ApplicationRepository (M6, F1)
  src/main/java/com/monex/auth/web/                                 [crear]  AuthController placeholder + ruta protegida de prueba
  src/main/resources/application.yml                                [crear]  base común, sin secretos
  src/main/resources/application-dev.yml                            [crear]  perfil DEV
  src/main/resources/application-qa.yml                             [crear]  perfil QA/UAT
  src/main/resources/application-prod.yml                           [crear]  perfil PROD
  src/test/java/com/monex/auth/…                                    [crear]  unitarias + integración (§6)
  src/test/resources/                                              [crear]  stubs de IdP (WireMock) y secretos de prueba

database/
  V1__baseline_schema.sql                                         [crear]  registry_application + registry_application_history + audit_event (§10)

deploy/
  deployment.yaml                                                [crear]  réplicas, probes, secretRef (RNF-005)
  route.yaml                                                    [crear]  sin host público; comentario de exposición WAF
  networkpolicy.yaml                                            [crear]  aislamiento por defecto (RNF-003)
  poddisruptionbudget.yaml                                      [crear]  PDB
  secret-refs.example.yaml                                       [crear]  plantilla de referencias, SIN valores
  verify-axtel-connectivity.sh                                   [crear]  CS-11 (script, no ejecución real)

docs/
  README.md                                                     [crear]  índice
  architecture.md                                               [crear]  arquitectura de la plantilla (AC-13)
  configuration-contract.md                                     [crear]  contrato monex.* por ambiente (AC-13)
  secrets.md                                                    [crear]  mecanismo de resolución de secretos (AC-13)
  runbook-local.md                                              [crear]  arranque local y de pruebas (AC-13)

tests/e2e/
  README.md                                                     [crear]  alcance futuro (F7): Playwright + k6, no se ejecuta aquí

auth-admin-ui/README.md                                          [crear]  placeholder: stack pendiente de OQ-004
auth-consumer/README.md                                          [crear]  placeholder: stack pendiente de OQ-004
```

## 3. Decisiones técnicas

### D-01 — Java 21 (desviación consciente de `specs/architecture` §2.1)
`specs/architecture` §2.1 fija **17.0.11** `[derivado]`; US-001 pide **Java 21**. Se implementa Java 21 por indicación del equipo (es LTS y compatible con Spring Boot 3.3.5, que exige Java 17+). Se deja constancia en `design.md`, en `notes` de la historia y como paso explícito de `plan.md`: **actualizar `specs/architecture` §2.1 a Java 21.x LTS y cerrar OQ-002 con la versión exacta** antes de dar F0 por cerrada (`specs/modules` §6.2). Hasta entonces, el POM fija `maven.compiler.release=21` y un toolchain Java 21.

### D-02 — Un solo módulo Maven `auth-service` que aloja M0..M6
La historia pide un único módulo arrancable. `specs/architecture` §3 ya define `auth-service/` como módulo único con los paquetes de M1..M6, y `specs/modules` §6 ordena la implementación **por fases**, no por artefactos Maven. Se respetan ambas: un solo POM de módulo, con la frontera de paquetes y la regla de imports de §3.2.

### D-03 — Regla de imports verificada en el build
`specs/architecture` §3.2 define `web ─▶ routing ─▶ (IdentityProvider) ─▶ entra|wso2 ─▶ token ─▶ common`. Como en F0 casi todo es contrato, se materializa con:
- `entra/` y `wso2/` **solo** dependen de `common/` y de la interfaz `IdentityProvider`; ninguna clase de ellas es referenciada fuera de su paquete (RF-008).
- `common/`, `token/model` y `routing/RoutingRule` sin anotaciones de persistencia ni dependencias web (se prueban con JUnit puro).
- Un test de arquitectura (ArchUnit o equivalente, si la versión se confirma como dependencia permitida) valida la ausencia de dependencias inversas. Si ArchUnit resultara una dependencia fuera de §2, se sustituye por un test JUnit de análisis de imports — **sin** agregar dependencias sin "Ask first".

### D-04 — Perfil de ambiente explícito y fail-fast
`SPRING_PROFILES_ACTIVE` es obligatoria: `EnvironmentProfileValidator` (validador de configuración) aborta el arranque con mensaje explícito si no está definida o si no es uno de `dev|qa|prod`. Nunca se deduce por heurística (`specs/architecture` §4.2, `specs/modules` §3.4.2).

### D-05 — Resolución de secretos por referencia, nunca por valor
Cada propiedad sensible se modela como **dato no sensible + referencia**: por ejemplo `monex.entra.client-secret-ref` (nombre del Secret de OpenShift) y `monex.entra.client-secret-file` (ruta montada). `OpenShiftSecretsConfig`/`PlaceholderSecretResolver` leen el valor en runtime. Si el secreto obligatorio falta → arranque fail-fast (AC-08, RNF-001, DEC-004). Los archivos de perfil versionados **no contienen valores reales**: solo URIs de prueba sin credencial y referencias.

### D-06 — `ddl-auto=validate` + Flyway en `database/`
`specs/architecture` §10.4: el esquema lo crea Flyway, nunca Hibernate. La migración `V1__baseline_schema.sql` crea los esquemas `registry` y `audit` con las tablas de §10.1–§10.3. El modelo se marca `[derivado]` (OQ-003 abierto) y solo se incluye lo indispensable de F0; ampliarlo después requiere "Ask first".

### D-07 — Spring Security: cadena de filtros y resource server de base
Configuración mínima en F0: `SecurityFilterChain` con resource server JWT (issuer propio placeholder, `jwk-set-uri` parametrizado), `GET /actuator/health` y `GET /actuator/info` públicos, y **una ruta de prueba protegida** (`/api/v1/internal/ping`) para que AC-05 se pueda verificar (401 sin token / 200 con token válido firmado por la clave de prueba). Los flujos OIDC/SAML reales pertenecen a F3.

### D-08 — Dependencias: exactamente la tabla §2.1
Todas las versiones vienen del BOM de Spring Boot 3.3.5 salvo las declaradas explícitamente en §2.1: Flyway 10.10.0, PostgreSQL JDBC 42.7.4, Nimbus JOSE+JWT 9.37.3, Bouncy Castle 1.78.1, Resilience4j 2.2.0, Testcontainers 1.20.3, WireMock 3.9.2. Spotless/Checkstyle/ErrorProne son plugins de build de §7.1 (`[derivado]`) y no cuentan como dependencias de runtime; el escaneo de dependencias (OWASP Dependency-Check `[derivado]`) se configura en el build.

### D-09 — Quality gate en `./mvnw clean verify`
Ciclo de vida: `validate` → Spotless `check` + Checkstyle (bloquean) → `compile` → `test` (Surefire: unitarias; Failsafe: `*IT` con Testcontainers/WireMock, tag `integration`) → `verify` → escaneo de dependencias + JaCoCo (umbral de línea 0.80, rama 0.70, de §6). El perfil `-Pskip-it` omite Testcontainers para entornos sin Docker (`specs/architecture` §5).

### D-10 — Manifiestos ARO declarativos, sin ejecución
`deploy/` contiene YAML declarativo para OpenShift 4.15.x: Deployment con réplicas múltiples, `readinessProbe`/`livenessProbe` sobre `/actuator/health/readiness|liveness`, PDB, Route y NetworkPolicy. **No** se ejecuta `oc apply` contra DEV/QA/PROD (§4.7, DEC-009). Las referencias a secretos usan `secretKeyRef`/`secretName`, sin valores.

### D-11 — Placeholders de front sin stack
`auth-admin-ui/` y `auth-consumer/` se crean como directorios con `README.md` que declaran el stack pendiente de OQ-004. No se crea `package.json`, ni `angular.json`, ni código Angular: hacerlo fijaría un stack no confirmado.

### D-12 — Trazabilidad de RF sin lógica prematura
AC-14 pide una prueba por cada RF-001..RF-008 habilitado por la plantilla o un placeholder etiquetado. En F0 la plantilla **habilita** los contratos pero no implementa los flujos: por eso la verificación es doble — (a) pruebas reales del contrato de la plantilla (arranque, seguridad, config, esquema) y (b) clases de test etiquetadas `placeholder` por RF para las historias posteriores (F1..F6), de modo que la cobertura de CS-03 queda registrada sin fingir implementación.

## 4. Contrato de configuración (`monex.*`)

| Prefijo | Contenido | Origen del valor sensible |
|---|---|---|
| `monex.entra.*` | tenant, client-id, issuer, jwk-set-uri, authorization/token endpoint, `*-secret-ref` | OpenShift Secret (RNF-001) |
| `monex.wso2.*` | host, endpoints SAML/OIDC, `service-user`, `*-secret-ref`, timeouts | OpenShift Secret |
| `monex.registry.*` | datasource URL, usuario, `password-secret-ref`, esquema, Flyway | OpenShift Secret |
| `monex.token.signing.*` | algoritmo (RS256), `private-key-secret-ref`/`-file`, `kid`, TTL | OpenShift Secret |
| `monex.audit.*` | esquema, destino, retención, cola | — |
| `monex.secrets.*` | raíz de secretos montados, prefijo, modo de resolución | — |

Los tres perfiles (`application-dev.yml`, `application-qa.yml`, `application-prod.yml`) difieren en URIs, timeouts, réplicas esperadas y política de exposición; ninguno contiene credenciales.

## 5. Dependencias con otros changes
- F1 (M4 token-service, M6 app-registry) depende de los contratos `token/` y `registry/` que este change crea.
- F2 (M1 fachada) depende de `IdentityProvider` definido aquí.
- F3 (M2/M3) implementa los adaptadores `entra/` y `wso2/` hoy vacíos.
- F4/F5 (M5/M7) y F6 (M8) se apoyan en `common/`, `audit/` y `registry/`.

## 6. Referencias
- `specs/architecture/spec.md` §2, §3, §4, §5, §6, §7, §7.1, §10, §11, §14, §16.
- `specs/modules/spec.md` §3, §4, §5, §6.
- `specs/product/spec.md` §3.1, §7.
- `.devspace/project-spec.json` → `agent_guidelines`, RF-001..RF-008, RNF-001..RNF-006, DEC-004, DEC-007, DEC-009, OQ-002, OQ-003, OQ-004.
- `.devspace/stories/US-001/story.json` → AC-01..AC-15.
