# Progress Log - CHG-20261215-001

## Entries
- 2026-12-15T17:31:01.494Z: Change created.
- 2026-12-15T17:45:00.000Z: Historia US-003 creada (`.devspace/stories/US-003/story.json`) con 6 criterios de aceptación y
  `linked_requirements: [RF-001]`; change CHG-20261215-001 creado y artefactos de scaffolding rellenados con fundamento en el
  código real: `proposal.md` (alcance y riesgos), `design.md` (ruta `/api/v1/stub/**`, DTOs en `web/`, reuso de
  `ApplicationIdValidator`, `StubProperties` con `@ConditionalOnProperty`, `permitAll` acotado, modo standalone opt-in),
  `plan.md` (8 tareas y archivos afectados), `tasks.json` (TASK-001..TASK-008) y `tests.json` (SCN-001..SCN-006 con
  `acceptance_criteria_refs` en formato US-003#K). Deltas de arquitectura, product y modules redactados. Base del repo
  verificada: `SecurityConfig` (regla de `permitAll` de documentación de US-002 y `authenticated()` de
  `/api/v1/internal/**`), `GlobalExceptionHandler` (mapea `MethodArgumentNotValidException` a 400 con el sobre §15.5 y
  `NoResourceFoundException` a 404), `ApplicationIdValidator.FORMAT`, `RequestContextProvider`, `DocsProperties` (patrón de
  propiedades tipadas), `RegistryDataSourceConfig` y `EnvironmentProfileValidator` (arranque fail-fast).
- 2026-12-15T18:02:00.000Z: TASK-001 done — `config/StubProperties.java` creado (`monex.stub.login.enabled` y
  `monex.stub.standalone`, defaults `false`, constantes de nombre de propiedad). TASK-002 done — `web/StubLoginRequest.java`
  (id `@NotBlank @Size(1..64)`; app `@NotBlank @Pattern` literal case-insensitive sincronizado con
  `ApplicationIdValidator.FORMAT` por el guardian `StubLoginRequestTest`; los valores de anotación exigen constante de
  compilación, por eso el literal + test guardian en lugar de `.pattern()`) y `web/StubLoginResponse.java` (status,
  authenticated, message, received, applicationId, correlationId, timestamp; sin token/claims/jti). TASK-003 done —
  `web/StubLoginController.java` (`POST /api/v1/stub/login`, `@ConditionalOnProperty monex.stub.login.enabled=true`,
  normaliza `app`, solo depende de `RequestContextProvider`; sin catálogo/proveedores/auditoría/persistencia).
- 2026-12-15T18:06:00.000Z: TASK-004 done — `SecurityConfig` con `permitAll` de `/api/v1/stub/**` antes de
  `anyRequest().authenticated()`; reglas previas intactas (docs OpenAPI y `/api/v1/internal/**`). TASK-005 done —
  `application.yml` base con `monex.stub.login.enabled: false` + `standalone: false` y documento condicional
  (`spring.config.activate.on-property: monex.stub.standalone`) que excluye los auto-configs de JDBC/Flyway/JPA;
  `application-dev.yml` con `enabled: true` (qa/prod heredan el false, sin tocar); `RegistryDataSourceConfig` anotado con
  `@ConditionalOnProperty(monex.stub.standalone=false, matchIfMissing=true)`; `EnvironmentProfileValidator` omite
  `monex.secrets.required` en standalone (constructor ampliado con `StubProperties`; test existente actualizado) y
  `config/EnvironmentStartupGuard.java` nuevo deja log de warning del opt-in.
- 2026-12-15T18:09:00.000Z: TASK-007 done — `docs/configuration-contract.md` con sección `monex.stub` (tabla
  base/dev/qa-prod + aclaración MONEX_STUB_* vs MONEX_SECRET_*) y `docs/runbook-local.md` con stub en dev, ejemplo
  `curl`, modo standalone y troubleshooting. Delta de arquitectura del change ya contenía ruta stub y propiedad de
  entorno (redactado en scaffolding, sin cambios de diseño durante la implementación).
- 2026-12-15T18:12:00.000Z: TASK-006 in-progress — creados `StubLoginEndpointIT` (200 contrato + sin token/claims/jti +
  3 casos 400 con sobre común), `StubLoginDisabledIT` (404 real + ping interno 401), `StubLoginSecurityIT`
  (`@WebMvcTest`: 200 sin token, propagación X-Correlation-Id, 400 con sobre, ping interno 401), `StubPropertiesTest`
  (defaults, binding, nombres de contrato, standalone omite secretos, YAML por perfil base/dev/qa/prod),
  `StubLoginRequestTest` (guardian del literal @Pattern + acepta/rechaza) y `StubLoginIsolationTest` (reflexión: sin
  catálogo/proveedores/auditoría/persistencia/red; campos de respuesta acotados). Guardianes existentes SIN cambios.
  Corrida unitaria: 112 tests, 0 fallos (Spotless y Checkstyle en 0). Primer `verify` con Docker: StubLoginEndpointIT
  5/5 y StubLoginDisabledIT 2/2 verdes; fallo propio en StubLoginSecurityIT corregido (el slice @WebMvcTest no carga
  InternalPingController, se afirma solo el 401 sin token; el caso con JWT lo cubre InternalPingSecurityIT).
- 2026-12-15T18:16:00.000Z: TASK-008 in-progress — `./mvnw clean verify` completo relanzado en segundo plano tras
  `spotless:apply` (violation de line endings corregida). Pendiente: confirmar BUILD SUCCESS con JaCoCo 0.80/0.70,
  guardianes en verde y sin secretos nuevos; luego marcar TASK-006/TASK-008 done y SCN-003..SCN-006 passing.
- 2026-12-15T18:22:00.000Z: Corregido el arranque standalone tras detectar que el auto-config debía excluirse antes del refresco del contexto:
  añadido `StubStandaloneEnvironmentPostProcessor` registrado en `META-INF/spring.factories`, que añade las exclusiones de
  JDBC/Flyway/JPA solo cuando `monex.stub.standalone=true`; eliminado el documento condicional de `application.yml` para no
  afectar el perfil normal. `StubStandaloneIT` ejecutado con éxito (1/1): contexto completo sin DataSource ni JPA y POST del
  stub 200 sin secretos/JWT. Actualizados diseño, plan, delta de arquitectura y documentación para reflejar el mecanismo real.
  También corregido el test de aislamiento (acepta la constante String pública del controlador); suite unitaria completa
  después del fix: BUILD SUCCESS, 0 fallos. Gate `clean verify` secuencial re-lanzado; pendiente su salida final.
- 2026-12-15T18:25:00.000Z: TASK-006 done — `StubLoginSecurityIT` corregida y la suite completa de integración termina con
  33 pruebas, 0 fallos/errores; `StubStandaloneIT` valida el `EnvironmentPostProcessor` con el YAML base sin exclusiones
  globales. TASK-008 done — `mvnw.cmd -q spotless:apply && mvnw.cmd clean verify` termina en BUILD SUCCESS: Spotless limpio,
  Checkstyle 0 violaciones, JaCoCo todos los umbrales satisfechos (0.80 líneas/0.70 ramas), guardianes
  `PackageBoundaryArchitectureTest` y `NoSecretsInRepositoryTest` en verde. SCN-001..SCN-006 passing; no se añadieron
  secretos ni se tocaron los umbrales. Cola completa (8/8); change permanece `in-progress`, pendiente de `/verify`.
- 2026-12-15T18:36:00.000Z: Verificación de punta a punta — gate `mvnw.cmd clean verify` re-ejecutado con evidencia fresca
  (BUILD SUCCESS; Spotless 0, Checkstyle 0, JaCoCo íntegro, 33 IT sin fallos; StubLoginEndpointIT 5/5, StubLoginDisabledIT
  2/2, StubLoginSecurityIT 4/4, StubStandaloneIT 1/1). AC-01..AC-06 contrastados uno a uno contra el código real
  (DTO/controlador/SecurityConfig/YAML), sin huecos. `acceptance_criteria_refs` de SCN-001..SCN-006 en formato US-003#K
  cubriendo los 6 criterios. `sdd verify_change`: status verified, 0 errores, 0 advertencias (8 tasks, 6 tests).
