# Plan — CHG-20261215-001 (US-003)

## Orden de ejecución

| # | Tarea | Resultado verificable |
|---|---|---|
| 1 | TASK-001 | Propiedades tipadas `config/StubProperties` con `monex.stub.login.enabled` (default `false`) y `monex.stub.standalone` (default `false`). |
| 2 | TASK-002 | DTOs `web/StubLoginRequest` (validación `id`/`app`) y `web/StubLoginResponse` (estado simulado). |
| 3 | TASK-003 | `web/StubLoginController` con `@ConditionalOnProperty`, sin dependencias de catálogo/proveedor/auditoría. |
| 4 | TASK-004 | `SecurityConfig`: `permitAll` de `/api/v1/stub/**` sin tocar `/api/v1/internal/**` ni las rutas de documentación. |
| 5 | TASK-005 | Configuración por ambiente: base deshabilitada, `dev` habilitada, y modo standalone opt-in para arranque local sin base de datos ni secretos. |
| 6 | TASK-006 | Pruebas: endpoint, validación, estado deshabilitado, seguridad y propiedades. |
| 7 | TASK-007 | Docs (`configuration-contract.md`, `runbook-local.md`) y delta de arquitectura si procede. |
| 8 | TASK-008 | Gate final: `./mvnw clean verify` en verde, guardianes y umbrales intactos. |

## Archivos que se crearán o modificarán

**Crear**
- `auth-service/src/main/java/com/monex/auth/config/StubProperties.java`
- `auth-service/src/main/java/com/monex/auth/web/StubLoginRequest.java`
- `auth-service/src/main/java/com/monex/auth/web/StubLoginResponse.java`
- `auth-service/src/main/java/com/monex/auth/web/StubLoginController.java`
- `auth-service/src/test/java/com/monex/auth/web/StubLoginEndpointIT.java`
- `auth-service/src/test/java/com/monex/auth/web/StubLoginDisabledIT.java`
- `auth-service/src/test/java/com/monex/auth/web/StubLoginSecurityIT.java`
- `auth-service/src/test/java/com/monex/auth/config/StubPropertiesTest.java`
- `auth-service/src/test/java/com/monex/auth/web/StubLoginRequestTest.java`
- `auth-service/src/test/java/com/monex/auth/web/StubLoginIsolationTest.java`
- `auth-service/src/test/java/com/monex/auth/web/StubStandaloneIT.java`

**Modificar**
- `auth-service/src/main/java/com/monex/auth/config/SecurityConfig.java` — regla `permitAll` de `/api/v1/stub/**`.
- `auth-service/src/main/java/com/monex/auth/config/RegistryDataSourceConfig.java` — modo standalone (sin `DataSource`).
- `auth-service/src/main/java/com/monex/auth/config/EnvironmentProfileValidator.java` — omisión del exigido de secretos en modo standalone.
- `auth-service/src/main/java/com/monex/auth/config/StubStandaloneEnvironmentPostProcessor.java` y `auth-service/src/main/resources/META-INF/spring.factories` — exclusión condicional de auto-configs JDBC/Flyway/JPA en modo standalone.
- `auth-service/src/main/resources/application.yml` — `monex.stub.login.enabled: false` en la base.
- `auth-service/src/main/resources/application-dev.yml` — `monex.stub.login.enabled: true`.
- `docs/configuration-contract.md` — sección `monex.stub`.
- `docs/runbook-local.md` — modo standalone y ejemplo de `curl`.
- `.devspace/changes/CHG-20261215-001/specs/architecture/spec.md` — delta: ruta stub y propiedad de entorno.

**No se tocan**
- `pom.xml` y `auth-service/pom.xml` (no hay dependencias nuevas).
- `monex.secrets.required` de los tres perfiles (no hay secretos nuevos).
- `PackageBoundaryArchitectureTest` y `NoSecretsInRepositoryTest` (guardianes, deben seguir pasando sin cambios).
- `application-qa.yml` y `application-prod.yml` (heredan el `false` de la base).
- Umbrales de JaCoCo (`0.80` líneas / `0.70` ramas).

## Verificación

```bash
# Con Docker (ITs)
JAVA_HOME="C:\Program Files\Java\jdk-21" DOCKER_HOST=tcp://localhost:2375 ./mvnw clean verify

# Sin Docker
JAVA_HOME="C:\Program Files\Java\jdk-21" ./mvnw -Pskip-it clean verify
```

## Prueba manual en local

```bash
export SPRING_PROFILES_ACTIVE=dev
export MONEX_STUB_STANDALONE=true          # arranca sin base de datos ni secretos
./mvnw -pl auth-service spring-boot:run

curl -X POST http://localhost:8080/api/v1/stub/login \
  -H "Content-Type: application/json" \
  -H "X-Correlation-Id: demo-001" \
  -d '{"id":"req-001","app":"banca-personas"}'
```
