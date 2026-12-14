# Proposal - CHG-20261214-001

## Title
Implementar US-002 - Documentación OpenAPI 3 con Swagger UI en auth-service, habilitada solo para dev

## Summary
Integra springdoc-openapi-starter-webmvc-ui 2.6.0 en auth-service (dependencia gestionada en el POM padre y registrada en specs/architecture §2.1 vía delta), con Swagger UI habilitada solo en el perfil `dev` mediante `monex.docs.swagger-ui.enabled` cableada a `springdoc.api-docs.enabled`/`springdoc.swagger-ui.enabled` (base `application.yml` deshabilitada por defecto; qa/prod heredan → 404), `permitAll` de las rutas de documentación en SecurityConfig sin debilitar `/api/v1/internal/**` ni actuator, pruebas de la bandera habilitada/deshabilitada (IT con Testcontainers + test estructural YAML) y actualización de docs/configuration-contract.md y docs/runbook-local.md. No cambia el contrato REST, no añade endpoints de producto ni relaja JaCoCo.

## Target Stories
- US-002 — Documentación OpenAPI 3 con Swagger UI en auth-service, habilitada solo para dev.

## Estado real del repo (verificado)
El change anterior (CHG-20261211-001, plantilla F0) fue **aplicado y archivado**: US-001 está `done` y el código existe. Los archivos relevantes para esta historia son reales y ya fueron leídos:

| Archivo | Estado actual |
|---|---|
| `pom.xml` (padre) | Spring Boot 3.3.5, Java 21, `dependencyManagement` con BOM Testcontainers antes del de Boot + versiones §2.1 (Flyway 10.10.0, postgresql 42.7.4, nimbus 9.37.3, bouncycastle 1.78.1, resilience4j 2.2.0, testcontainers 1.21.4, wiremock 3.9.2); repo de Shibboleth para OpenSAML. **No hay springdoc.** |
| `auth-service/pom.xml` | Starters web/security/oauth2/saml2/jpa/actuator + plugins Spotless/Checkstyle en `validate`, Failsafe (`excludedGroups=placeholder`), JaCoCo 0.80/0.70 en BUNDLE, OWASP con `-Psecurity-scan`. **No hay springdoc.** |
| `auth-service/src/main/java/com/monex/auth/config/SecurityConfig.java` | `SecurityFilterChain` STATELESS sin CSRF: `permitAll` solo en `/actuator/health`, `/actuator/health/**`, `/actuator/info`, `/actuator/prometheus`; `/api/v1/internal/**` y `anyRequest` autenticados; resource server JWT; `RequestContextFilter` con `addFilterBefore`. **No hay reglas de documentación.** |
| `application.yml` / `application-dev.yml` / `application-qa.yml` / `application-prod.yml` | Contrato `monex.*` (entra, wso2, registry, token.signing, audit, secrets, security). **No existe `monex.docs.*` ni `springdoc.*`.** |
| `auth-service/src/main/java/com/monex/auth/common/security/RequestContextFilter.java` | `OncePerRequestFilter` global (`@Order(HIGHEST_PRECEDENCE+10)`), siempre responde `X-Correlation-Id`. |
| `auth-service/src/test/java/com/monex/auth/web/{InternalPingSecurityIT,ObservabilityEndpointsIT}.java` | Patrones probados: `@WebMvcTest` con `@Import(SecurityConfig, RequestContextFilter, RequestContextProvider)` e IT full-boot con Testcontainers `postgres:16-alpine`, secretos en `createSecretsRoot()` y `spring.flyway.locations=filesystem:../database`. |
| `auth-service/src/test/java/com/monex/auth/{NoSecretsInRepositoryTest,architecture/PackageBoundaryArchitectureTest}.java` | Guardianes existentes que AC-06 exige que sigan pasando. |
| `docs/configuration-contract.md`, `docs/runbook-local.md` | Contrato `monex.*` por ambiente y runbook local; ambos requieren la nueva sección de documentación (AC-07). |
| `deploy/route.yaml` | La exposición fuera del clúster la autoriza el WAF (RNF-003/RNF-004); no se toca en este change. |

## Goals
1. Declarar `springdoc-openapi-starter-webmvc-ui` **2.6.0** (línea compatible con Boot 3.3.x) con versión gestionada en `dependencyManagement` del POM padre y dependencia en `auth-service/pom.xml` (AC-01).
2. Hacer la habilitación explícita y por ambiente: `monex.docs.swagger-ui.enabled: true` **solo** en `application-dev.yml`, con `application.yml` base y qa/prod deshabilitados/heredando deshabilitado, de modo que `/swagger-ui/**` y `/v3/api-docs/**` respondan **404** cuando la bandera está desactivada (AC-02).
3. Añadir en `SecurityConfig` el `permitAll` estático de `/swagger-ui/**`, `/swagger-ui.html` y `/v3/api-docs/**` sin tocar las reglas actuales de actuator ni la exigencia de JWT en `/api/v1/internal/**` (AC-03).
4. Conservar la correlación: las rutas de documentación siguen atravesando `RequestContextFilter` y la respuesta lleva `X-Correlation-Id` (AC-04).
5. Cubrir con pruebas: 200 + documento OpenAPI 3.x con bandera activa; 404 sin bandera; `/api/v1/internal/**` sigue 401 sin token; sin relajar los umbrales JaCoCo (AC-05).
6. Mantener el build en verde: `./mvnw clean verify` con Spotless/Checkstyle en `validate`, `PackageBoundaryArchitectureTest` y `NoSecretsInRepositoryTest` pasando sin cambios (AC-06).
7. Actualizar `docs/configuration-contract.md` (sección `monex.docs.*`) y `docs/runbook-local.md` (cómo abrir Swagger UI en local) (AC-07).
8. Registrar la nueva dependencia en `specs/architecture` §2.1 mediante el delta del change (mismo precedente que el repositorio de Shibboleth).

## Non-Goals
- No se añade ningún endpoint de producto ni se cambia el contrato REST de la fachada (los endpoints de autenticación son F2/F5).
- No se publica la documentación fuera del clúster: `deploy/route.yaml`, NetworkPolicy y las reglas del WAF no se modifican (RNF-003/RNF-004; la exposición la autoriza Monex).
- No se crea un `EnvironmentPostProcessor` ni auto-configuración propia para puenteaer `monex.docs.*` → springdoc: la coherencia se asegura por YAML + prueba estructural (ver D-02).
- No se relajan umbrales de JaCoCo, Checkstyle ni del escaneo OWASP (AC-05/AC-06).
- No se habilita Swagger UI en qa/prod ni se añade perfil de "documentación productiva".
- No se documenta el catálogo con anotaciones `@Operation` de negocio: esa documentación se enriquecerá cuando existan los endpoints reales.

## Risks
| Riesgo | Impacto | Mitigación |
|---|---|---|
| **Dependencia fuera de §2.1** (agent_guidelines: "Ask first" para nuevas dependencias) | Violación de la frontera del stack | AC-01 exige el **delta de arquitectura** del change; precedentes en el repo: repositorio de Shibboleth y Testcontainers 1.21.4 quedaron registrados igual. La historia ya decidió la incorporación (US-002); este change solo formaliza el registro. |
| **Versión incompatible de springdoc** (2.7.x apunta a Boot 3.4) | Errores de arranque o endpoints rotos | Fijar **2.6.0** (verificado: línea 2.6.x ↔ Boot 3.3.x); gestionada por propiedad `${springdoc.version}` en el padre para un único punto de cambio. |
| **Exposición accidental en qa/prod** | Fuga de superficie interna | Doble deshabilitación: `springdoc.api-docs.enabled=false` y `springdoc.swagger-ui.enabled=false` en `application.yml` base (qa/prod heredan), verificada por prueba estructural por perfil + IT de 404; el `permitAll` no crea la ruta, solo deja pasar la que ya existe. |
| **IT requiere Docker** (Testcontainers) | El 200/404 real no corre en máquinas sin Docker | Patrón `-Pskip-it` existente; el 200/404 se complementa con el test estructural YAML (sin Docker). En la máquina del proyecto: `JAVA_HOME=C:\Program Files\Java\jdk-21`, `DOCKER_HOST=tcp://localhost:2375`. |
| **springdoc no registra sus endpoints en slices `@WebMvcTest`** | Falsa confianza en pruebas de slice | Las aserciones de comportamiento (200/404) se hacen en IT **full-boot** (patrón de `ObservabilityEndpointsIT`), no en slices. |
| **Desalineación entre la bandera `monex.docs.*` y las claves springdoc** | El 404 en qa/prod dejaría de ser real | El test estructural exige coherencia de las tres claves por perfil (base/dev/qa/prod). |

## Trazabilidad
US-002 ↔ RF-001 (documenta el contrato REST de la fachada estandarizada por esa RF). AC-01..AC-07 cubiertos en `tasks.json`/`tests.json`.
