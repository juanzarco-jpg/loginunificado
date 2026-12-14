# Plan - CHG-20261214-001

## Estrategia
Un solo eje de cambio (documentación dev) ejecutado en orden: dependencia → configuración → seguridad → pruebas → docs → delta de arquitectura. Cada paso deja `./mvnw clean verify` en verde.

## Fase 1 — Dependencia (TASK-001)
1. En `pom.xml` (padre): añadir `<springdoc.version>2.6.0</springdoc.version>` junto a las demás propiedades de §2.1 y, en `dependencyManagement`, la entrada `org.springdoc:springdoc-openapi-starter-webmvc-ui:${springdoc.version}` (comentario: nueva dependencia fuera del BOM de Boot, registrada en specs/architecture §2.1 por el delta de este change).
2. En `auth-service/pom.xml`: añadir la dependencia sin versión, junto a los starters web (comentario: documentación OpenAPI 3 + Swagger UI, solo DEV — RF-001, AC-01).
3. Verificar: `./mvnw -pl auth-service dependency:tree -Dincludes=org.springdoc` resuelve 2.6.0 desde el repo local.

## Fase 2 — Configuración por ambiente (TASK-002)
4. En `application.yml`: bloque `monex.docs` con `swagger-ui.enabled: false` y bloque `springdoc` con `api-docs.enabled: false` y `swagger-ui.enabled: false` (desactivado por defecto; D-02).
5. En `application-dev.yml`: las tres claves en `true`.
6. En qa/prod: **no añadir** nada (heredan el `false` de la base) — decisión explícita, no omisión.
7. Crear `DocsProperties.java` (`@ConfigurationProperties(prefix = "monex.docs")`, campo `swagger-ui.enabled` default `false`) en `com.monex.auth.config`, estilo de `SecurityProperties` (D-03); queda registrado por `@ConfigurationPropertiesScan` de `AuthApplication`.
8. Verificar: el test estructural (Fase 4) valida las 12 combinaciones (4 YAML × 3 claves).

## Fase 3 — Seguridad (TASK-003)
9. En `SecurityConfig.java`: añadir `.requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()` **antes** de las reglas actuales; no tocar actuator, `/api/v1/internal/**`, `anyRequest`, resource server ni `RequestContextFilter` (D-04).
10. Verificar: compila y `InternalPingSecurityIT` sigue pasando sin cambios.

## Fase 4 — Pruebas (TASK-004)
11. Crear `auth-service/src/test/java/com/monex/auth/web/OpenApiDocumentationIT.java` (IT full-boot con Testcontainers, patrón `ObservabilityEndpointsIT`): con perfil dev y secretos temporales → (a) `GET /v3/api-docs` 200 con `openapi` empezando por "3.", (b) `GET /swagger-ui/index.html` 200, (c) `GET /swagger-ui.html` → redirige a `/swagger-ui/index.html`, (d) `X-Correlation-Id` en la respuesta de api-docs, (e) `GET /api/v1/internal/ping` 401 sin token.
12. Añadir al mismo archivo la clase/escenario con `properties` que fuerzan `monex.docs.swagger-ui.enabled=false`, `springdoc.api-docs.enabled=false`, `springdoc.swagger-ui.enabled=false`: `/v3/api-docs` y `/swagger-ui/index.html` responden 404 (y la ruta interna sigue 401).
13. Crear `auth-service/src/test/java/com/monex/auth/config/DocsConfigurationTest.java` (unitario estructural, patrón `MultiEnvironmentConfigurationTest`): base/qa/prod con las tres claves en `false`; dev con las tres en `true`; `DocsProperties` default `false`.
14. Verificar: `./mvnw -pl auth-service test` (unitarias) y las IT con Docker (`DOCKER_HOST=tcp://localhost:2375`, `JAVA_HOME=C:\Program Files\Java\jdk-21` en la máquina del proyecto).

## Fase 5 — Documentación y delta (TASK-005)
15. `docs/configuration-contract.md`: sección `## monex.docs (documentación)` con la tabla de D-04 del design (base/dev/qa/prod) y la advertencia de que qa/prod la heredan deshabilitada.
16. `docs/runbook-local.md`: nueva subsección en "Arranque local" con `SPRING_PROFILES_ACTIVE=dev ./mvnw -pl auth-service spring-boot:run` → abrir `http://localhost:8080/swagger-ui/index.html`; nota de que en qa/prod responde 404.
17. Delta: `.devspace/changes/CHG-20261214-001/specs/architecture/spec.md` — fila §2.1 `springdoc-openapi-starter-webmvc-ui | 2.6.0 | Documentación OpenAPI 3 + Swagger UI, habilitada solo en DEV (RF-001)`.

## Fase 6 — Gate final (TASK-006)
18. `./mvnw clean verify` completo (unitarias + IT con Docker + Spotless/Checkstyle + JaCoCo 0.80/0.70).
19. Confirmar que `PackageBoundaryArchitectureTest` y `NoSecretsInRepositoryTest` pasan sin modificaciones (AC-06).
20. Confirmar umbrales JaCoCo intactos en `auth-service/pom.xml` (AC-05) y que springdoc 2.6.0 aparece en `dependency:tree`.

## Dependencias y orden
TASK-001 → TASK-002 → TASK-003 → TASK-004 → TASK-005 → TASK-006.
La Fase 4 necesita las Fases 1–3 completas; el gate final cierra el change.

## Fuera de este plan
- Exposición de Swagger fuera del clúster (Route/WAF: Monex).
- Endpoints de producto para documentar (F2/F5).
- Cambios a `deploy/`, validadores o al filtro de correlación.

## Definición de terminado
- AC-01..AC-07 de US-002 cubiertos por TASK-001..TASK-006 y SCN-001..SCN-006.
- `./mvnw clean verify` verde; sin cambios en guardianes de arquitectura ni de secretos.
- Con perfil dev: Swagger UI accesible en local; con qa/prod: 404 real en ambas rutas.
- Delta de arquitectura §2.1 registrado; docs actualizadas.
