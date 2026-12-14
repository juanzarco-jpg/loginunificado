# Plan - CHG-20261211-001

## Estrategia
Construir la plantilla de abajo hacia arriba, en el orden de la fase F0 de `specs/modules` §6, de modo que cada paso deje el repo en estado verde (`./mvnw clean verify` pasa) y cada entregable sea verificable.

## Fase 0 — Andamiaje de build (TASK-001, TASK-002)
1. Crear `pom.xml` padre: `<packaging>pom</packaging>`, parent `spring-boot-starter-parent:3.3.5`, `properties` con `java.version=21` y `maven.compiler.release=21`, `dependencyManagement` con `spring-boot-dependencies:3.3.5` (BOM) y las versiones explícitas de §2.1 (Flyway 10.10.0, postgresql 42.7.4, nimbus-jose-jwt 9.37.3, bcprov/bcpkix 1.78.1, resilience4j 2.2.0, testcontainers 1.20.3, wiremock 3.9.2), `pluginManagement` con spring-boot-maven-plugin, spotless-maven-plugin, maven-checkstyle-plugin, jacoco-maven-plugin, maven-failsafe-plugin, owasp dependency-check-maven.
2. Añadir `mvnw`, `mvnw.cmd` y `.mvn/wrapper/maven-wrapper.properties` (Maven Wrapper) para que `./mvnw` funcione sin pasos manuales.
3. Crear `.gitignore` (secretos, `*.pkcs12`, `.env`, `target/`, `node_modules/`) y `.editorconfig` (línea 120, UTF-8, 2 espacios).
4. Verificar: `./mvnw -v` responde la versión de Java 21 y `./mvnw clean verify` termina sin módulos (build vacío verde).

## Fase 1 — Módulo `auth-service` arrancable (TASK-003, TASK-004)
5. Crear `auth-service/pom.xml` con el starter web, security, oauth2-resource-server, oauth2-client, data-jpa, actuator, validation, flyway, postgresql, nimbus, saml2-service-provider, bouncycastle, resilience4j y los test (starter-test, testcontainers-postgresql, wiremock).
6. Crear `AuthApplication` (`@SpringBootApplication`, escaneo `com.monex.auth`) y la estructura de paquetes `config/`, `common/{dto,error,context,security,validation}/`, `routing/`, `entra/`, `wso2/`, `token/`, `audit/`, `registry/`, `web/` con los contratos de `specs/modules` §3.1 y §4 (records `RequestContext`, `AuthenticationChannel`, `RoutingRule`, `CanonicalClaims`, `IssuedToken`, `TokenIntrospection`, `AuditEvent`, `AuditOutcome`; interfaces `IdentityProvider`, `TokenService`, `AuditRecorder`, `ApplicationRegistry`).
7. Crear `application.yml` + `application-dev.yml` / `application-qa.yml` / `application-prod.yml` **sin secretos** (solo referencias y URIs de prueba sin credencial).
8. Verificar: `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` levanta y responde en `/actuator/health`.

## Fase 2 — Configuración y secretos fail-fast (TASK-005, TASK-006)
9. Crear las clases `@ConfigurationProperties` (`EntraIdProperties`, `Wso2Properties`, `RegistryProperties`, `TokenSigningProperties`, `AuditProperties`, `SecretsProperties`) con validación JSR-380 (`@NotBlank`, `@Min/@Max`) y sin valores por defecto inseguros.
10. Crear `OpenShiftSecretsConfig` + `PlaceholderSecretResolver`: resolución por `secretRef` (nombre del Secret) y por ruta de archivo montado; nunca desde properties planas.
11. Crear `EnvironmentProfileValidator`: aborta el arranque con mensaje explícito si `SPRING_PROFILES_ACTIVE` no está definida o no pertenece a `dev|qa|prod`.
12. Verificar: tests que comprueben (a) arranque sin perfil → falla con mensaje claro; (b) arranque con perfil y secreto ausente → falla rápido; (c) arranque con secreto montado → OK.

## Fase 3 — Seguridad base (TASK-007)
13. Crear `SecurityConfig` con `SecurityFilterChain`: resource server JWT (issuer/jwk-set-uri parametrizados), actuator health/info públicos, ruta de prueba protegida `/api/v1/internal/ping`, y `RequestContextFilter` (X-Correlation-Id) registrado en la cadena.
14. Verificar: test de integración — 401 sin token, 200 con JWT firmado con la clave de prueba.

## Fase 4 — Persistencia y esquema (TASK-008, TASK-009)
15. Crear `database/V1__baseline_schema.sql` con los esquemas `registry` y `audit` y las tablas de `specs/architecture` §10.1–§10.3 (indices incluidos), y `V2__seed_reference_application.sql` opcional con una fila de ejemplo **sin valores de secreto** (solo `credential_secret_ref`).
16. Configurar `spring.jpa.hibernate.ddl-auto=validate` y Flyway con `locations=filesystem:database`.
17. Crear `ApplicationEntity`/`ApplicationRepository` mínimos (mapeo del catálogo) para que `ddl-auto=validate` tenga contra qué validar.
18. Verificar: test de integración con Testcontainers (PostgreSQL) que aplica las migraciones y valida el esquema.

## Fase 5 — Manifiestos de despliegue (TASK-010)
19. Crear `deploy/deployment.yaml` (réplicas múltiples, probes `/actuator/health/readiness|liveness`, `secretKeyRef`, PDB), `deploy/poddisruptionbudget.yaml`, `deploy/route.yaml` (sin host público), `deploy/networkpolicy.yaml` (deny por defecto + allow interno), `deploy/secret-refs.example.yaml` (solo referencias) y `deploy/verify-axtel-connectivity.sh` (CS-11).
20. Verificar: `oc apply --dry-run=client -f deploy/` solo como validación sintáctica, sin desplegar; y revisión manual de que no hay secretos.

## Fase 6 — Quality gate y pruebas (TASK-011, TASK-012)
21. Configurar Spotless (eclipse, import order `com, org, java`, sin wildcards, 120) y Checkstyle en fase `validate`; ErrorProne vía `-Xplugin` si la versión de JDK lo permite sin conflictos.
22. Configurar Failsafe (`*IT`, tag `integration`), JaCoCo con umbrales 0.80 línea / 0.70 rama, y OWASP Dependency-Check con `failOnHigh` y supresión documentada con fecha.
23. Crear las pruebas: unitarias de contratos/validadores; integración de arranque, seguridad, esquema y configuración; placeholders etiquetados por RF-001..RF-008.
24. Verificar: `./mvnw clean verify` verde; `./mvnw -Pskip-it clean verify` verde sin Docker; un fallo de estilo y un test rojo hacen fallar el build.

## Fase 7 — Documentación y cierre (TASK-013, TASK-014)
25. Escribir `docs/architecture.md`, `docs/configuration-contract.md`, `docs/secrets.md`, `docs/runbook-local.md` y `docs/README.md`.
26. Crear `tests/e2e/README.md` (alcance futuro F7) y los placeholders `auth-admin-ui/README.md`, `auth-consumer/README.md` (stack pendiente de OQ-004).
27. Actualizar `README.md` de la raíz con los comandos de arranque.
28. **Actualizar el spec**: `specs/architecture` §2.1 → Java 21.x LTS (desviación de US-001) y §16 → imagen base OpenJDK 21; registrar en `notes` de US-001 que la desviación quedó aplicada; cerrar OQ-002 cuando el equipo confirme la versión exacta (no se cierra unilateralmente).

## Dependencias y orden
TASK-001 → 002 → 003 → 004 → 005 → 006 → 007 → 008 → 009 → 010 → 011 → 012 → 013 → 014.
TASK-008 depende de TASK-004 (el esquema valida contra la entidad) y TASK-009 depende de TASK-008.
TASK-012 (pruebas de esquema) depende de TASK-009.

## Fuera de este plan
- Despliegues reales en DEV/QA/PROD y habilitación de ARO/WAF (Monex, §4.7).
- Lógica de F1..F7 (changes posteriores).
- Cierre unilateral de OQ-002/OQ-003/OQ-004: requieren respuesta del usuario/Monex.

## Definición de terminado
- `./mvnw clean verify` en verde desde un clon limpio (AC-01).
- AC-01..AC-15 cubiertos por tareas y escenarios de prueba.
- Sin secretos, llaves privadas ni URIs de credencial en el repo (verificable con grep sobre `.env`, `secret`, `password`, `pkcs12`).
- `specs/architecture` §2.1 alineado con Java 21 y desviación anotada en `notes` de US-001.
