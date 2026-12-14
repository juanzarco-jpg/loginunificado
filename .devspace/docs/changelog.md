# Change Log

## CHG-20261211-001 - plantilla
Archived at: 2026-12-14T18:57:56.844Z

CHG-20261211-001 — Plantilla base del monorepo (M0/F0): POM padre Java 21 + Spring Boot 3.3.5 con wrapper y quality gates (Spotless/Checkstyle en validate, JaCoCo 80% líneas / 70% ramas, OWASP fuera del build con -Psecurity-scan), módulo auth-service arrancable con resource server JWT + correlación X-Correlation-Id, fail-fast de perfiles/secretos, Flyway (esquemas registry/audit), manifiestos ARO, docs/ y CI en GitHub Actions.
Verificación: 97 pruebas unitarias + 13 de integración en verde (RegistrySchemaIT y ObservabilityEndpointsIT con PostgreSQL 16 efímero vía Testcontainers; se resolvió la incompatibilidad del cliente Java con el motor 29.x importando el BOM de Testcontainers antes del de Boot), 15/15 escenarios passing trazados a US-001#1..#15; verify_change selló verified con 0 errores y 0 warnings.
Fixes reales destapados por las pruebas: colisión del nombre de bean requestContextFilter con WebMvcAutoConfiguration (el servicio no habría arrancado en OpenShift), /actuator/prometheus fuera de permitAll (el scraper habría recibido 401), secretos dev con sufijo de ambiente no materializados en las ITs y observabilidad desactivada por Boot en tests (@AutoConfigureObservability).
Pendiente deliberado del equipo: OQ-002 (versión exacta de Java 21) y OQ-003 (motor PostgreSQL) siguen abiertas — por §6.2 de specs/modules, F0 no se da por cerrada hasta que se cierren; US-001 queda en testing.
