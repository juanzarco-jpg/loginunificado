# Design - CHG-20261214-001

## 1. Contexto
La plantilla F0 (CHG-20261211-001) ya está aplicada: `auth-service` es un módulo Spring Boot 3.3.5 / Java 21 arrancable con `SecurityConfig` funcional, `RequestContextFilter`, perfiles `dev|qa|prod` y quality gate (Spotless/Checkstyle en `validate`, Failsafe, JaCoCo 0.80/0.70, OWASP opcional). Esta historia añade **solo tooling de documentación**: OpenAPI 3 generada por springdoc + Swagger UI, activa únicamente en `dev`.

## 2. Archivos existentes a modificar (todos verificados con glob/read_file)

| Archivo | Acción | Cambio |
|---|---|---|
| `pom.xml` (padre) | modificar | Propiedad `<springdoc.version>2.6.0</springdoc.version>` + entrada en `dependencyManagement` |
| `auth-service/pom.xml` | modificar | Dependencia `org.springdoc:springdoc-openapi-starter-webmvc-ui` (versión heredada) |
| `auth-service/src/main/resources/application.yml` | modificar | Bloque `monex.docs.swagger-ui.enabled: false` + `springdoc.api-docs.enabled: false` / `springdoc.swagger-ui.enabled: false` (base segura por defecto) |
| `auth-service/src/main/resources/application-dev.yml` | modificar | `monex.docs.swagger-ui.enabled: true` + las dos claves springdoc en `true` |
| `auth-service/src/main/java/com/monex/auth/config/SecurityConfig.java` | modificar | `permitAll` para `/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**` |
| `auth-service/src/main/java/com/monex/auth/config/DocsProperties.java` | **crear** | `@ConfigurationProperties(prefix = "monex.docs")` con `swagger-ui.enabled` (contrato tipado, patrón de `SecurityProperties`) |
| `docs/configuration-contract.md` | modificar | Sección `monex.docs` |
| `docs/runbook-local.md` | modificar | Pasos para abrir Swagger UI en local |
| `.devspace/changes/CHG-20261214-001/specs/architecture/spec.md` | modificar | Delta §2.1: fila nueva de springdoc 2.6.0 |

### Archivos que NO se crean ni tocan
- `deploy/**` — sin cambios: la Route no expone Swagger fuera del clúster (RNF-003/RNF-004).
- `InternalPingController`, `RequestContextFilter`, validadores, registry/audit/token — sin cambios.
- `PackageBoundaryArchitectureTest`, `NoSecretsInRepositoryTest` — sin cambios; deben seguir en verde (AC-06).
- Sin `package.json` ni front.

## 3. Decisiones técnicas

### D-01 — Versión: springdoc **2.6.0** gestionada en el POM padre
La línea 2.6.x es la compatible con Boot 3.3.x (2.7.x apunta a Boot 3.4). La versión vive en `<properties>` del padre (`springdoc.version`) y la entrada de `dependencyManagement` la fija; `auth-service` declara la dependencia **sin versión**. Punto único de actualización futura. La entrada del BOM de springdoc (springdoc-openapi-starter-webmvc-ui) se coloca junto a las versiones explícitas de §2.1 (bloque de dependencias no gestionadas por el BOM de Boot).

### D-02 — Bandera `monex.docs.*` + doble deshabilitación en YAML
Se siguen **dos claves springdoc**: `springdoc.api-docs.enabled` (controla `/v3/api-docs/**`) y `springdoc.swagger-ui.enabled` (controla `/swagger-ui/**`). Solo la bandera de UI no bastaría: si `api-docs` quedara activo, el JSON del contrato seguiría expuesto en qa/prod aunque la UI no. Por eso:
- `application.yml` (base): `monex.docs.swagger-ui.enabled: false`, `springdoc.api-docs.enabled: false`, `springdoc.swagger-ui.enabled: false` → **desactivado por defecto**, qa/prod heredan.
- `application-dev.yml`: las tres claves en `true`.
- La coherencia entre la bandera del contrato y las claves springdoc se garantiza por **prueba estructural** (SCN-003): el puente programático (EnvironmentPostProcessor) se descarta por innecesario y por no añadir código de plataforma para algo resoluble declarativamente.

### D-03 — `DocsProperties` como contrato tipado
Nueva clase `com.monex.auth.config.DocsProperties` (`@ConfigurationProperties(prefix = "monex.docs")`, campo `swagger-ui.enabled` default `false`, estilo de `SecurityProperties`: getters/setters, sin valores inseguros). Motivo: el contrato de configuración del proyecto vive bajo `monex.*` (AC-07 y `docs/configuration-contract.md`); las claves `springdoc.*` son implementación. No se valida con JSR-380 obligatorio (`enabled` es opcional con default seguro `false`). Queda cubierta por `@ConfigurationPropertiesScan` existente en `AuthApplication`. La clase se usa en el test estructural y futura lógica de docs; springdoc sigue leyendo sus propias claves.

### D-04 — Reglas de seguridad: `permitAll` estático, condicionado por la existencia del recurso
`SecurityConfig.authorizeHttpRequests` añade antes de las reglas actuales:

```
.requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
```

- Es **estático** (decisión de la historia, note 3): el `permitAll` no crea endpoints; cuando springdoc está deshabilitado los paths no existen y el dispatcher responde **404** — no 200 ni 401. En qa/prod la documentación ni existe ni es alcanzable, y además la Route/WAF no la publica.
- Las reglas existentes **no cambian**: actuator sigue igual (`/actuator/health`, `/actuator/health/**`, `/actuator/info`, `/actuator/prometheus` públicos; el resto de actuator requiere token), `/api/v1/internal/**` sigue `authenticated()` y `anyRequest()` sigue `authenticated()`.
- Se mantiene `csrf().disable()` + STATELESS (la documentación es lectura; no hay formularios).

### D-05 — Correlación intacta (AC-04)
`RequestContextFilter` es `OncePerRequestFilter` global con `addFilterBefore(..., UsernamePasswordAuthenticationFilter.class)`: aplica también a las rutas permitidas (permitAll no salta filtros, solo autorización). No se toca el filtro; una prueba IT verifica `X-Correlation-Id` en la respuesta de `/v3/api-docs`.

### D-06 — Estrategia de pruebas
- **SCN-001 (IT full-boot, Docker/Testcontainers)**: patrón de `ObservabilityEndpointsIT` — `@SpringBootTest(RANDOM_PORT)` + `@ActiveProfiles("dev")` + secretos temporales + `spring.flyway.locations=filesystem:../database`; con `monex.docs.swagger-ui.enabled=true` → `GET /v3/api-docs` 200 con `openapi: 3.x` y `GET /swagger-ui/index.html` 200 (redirección `/swagger-ui.html` → `/swagger-ui/index.html` incluida); `X-Correlation-Id` presente.
- **SCN-002 (IT full-boot, Docker)**: mismo contexto pero `@SpringBootTest(properties = {"springdoc.api-docs.enabled=false","springdoc.swagger-ui.enabled=false","monex.docs.swagger-ui.enabled=false"})` → `/v3/api-docs` y `/swagger-ui/index.html` responden **404**, y `/api/v1/internal/ping` sigue **401** sin token. (Alternativa sin Docker no fiable para 404 real en slice; se elige IT para el comportamiento real.)
- **SCN-003 (unitario estructural, sin Docker)**: patrón `MultiEnvironmentConfigurationTest` — cargar los 4 YAML con `YamlPropertySourceLoader` y exigir coherencia: base/qa/prod con las tres claves en `false`; dev con las tres en `true`.
- **SCN-004 (IT)**: hereda la aserción de `/api/v1/internal/ping` 401 sin token del contexto con springdoc habilitado, para demostrar que el `permitAll` de documentación no debilitó la ruta protegida (AC-03/AC-05).
- **SCN-005 (gate)**: `./mvnw clean verify` verde (Spotless/Checkstyle en `validate`, JaCoCo sin relajar); `-Pskip-it` sin Docker; `PackageBoundaryArchitectureTest` y `NoSecretsInRepositoryTest` sin cambios y en verde. Nota: springdoc es dependencia de runtime documentada en §2.1 — `NoSecretsInRepositoryTest` no se ve afectado (no introduce secretos).
- **SCN-006 (documentación)**: `docs/configuration-contract.md` con sección `monex.docs` y `docs/runbook-local.md` con el flujo `SPRING_PROFILES_ACTIVE=dev ./mvnw -pl auth-service spring-boot:run` → `http://localhost:8080/swagger-ui/index.html`.

### D-07 — Delta de arquitectura obligatorio
El POM padre es la frontera del stack (§2.1). La nueva dependencia se registra en el delta del change (`.devspace/changes/CHG-20261214-001/specs/architecture/spec.md`, tabla 2.1) con versión exacta y justificación, igual que los precedentes del repo (Shibboleth repository, Testcontainers 1.21.4 sobre el BOM). Al aplicar, §2.1 gana la fila `springdoc-openapi-starter-webmvc-ui | 2.6.0 | Documentación OpenAPI 3 + Swagger UI, solo DEV (monex.docs.swagger-ui.enabled; api-docs y swagger-ui deshabilitados por defecto) [RF-001]`.

## 4. Contrato de configuración resultante (`monex.docs.*`)

| Propiedad | Base | dev | qa | prod |
|---|---|---|---|---|
| `monex.docs.swagger-ui.enabled` | `false` | `true` | (hereda false) | (hereda false) |
| `springdoc.api-docs.enabled` | `false` | `true` | (hereda false) | (hereda false) |
| `springdoc.swagger-ui.enabled` | `false` | `true` | (hereda false) | (hereda false) |

## 5. Dependencias con otros changes
- Depende del estado final de CHG-20261211-001 (aplicado: SecurityConfig, perfiles, quality gate, docs existen).
- No bloquea a F1/F2: springdoc documentará automáticamente los endpoints cuando existan.

## 6. Referencias
- `.devspace/stories/US-002/story.json` → AC-01..AC-07 y notes (decisiones previstas).
- `.devspace/project-spec.json` → RF-001, agent_guidelines ("Ask first: agregar dependencias nuevas"), RNF-003/RNF-004.
- `specs/architecture` §2.1 (tabla de dependencias), §15.1 (convenciones), §3.2 (regla de imports).
- Código verificado: `SecurityConfig.java`, `RequestContextFilter.java`, `pom.xml`, `auth-service/pom.xml`, `application*.yml`, `ObservabilityEndpointsIT.java`, `MultiEnvironmentConfigurationTest.java`, `docs/*.md`.
