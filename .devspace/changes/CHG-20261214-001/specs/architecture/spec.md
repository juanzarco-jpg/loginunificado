# Architecture Delta - CHG-20261214-001

## MODIFIED Requirements

### §2.1 Stack tecnológico (MODIFIED)

| Componente | Versión | Propósito |
|---|---|---|
| springdoc-openapi-starter-webmvc-ui | 2.6.0 | Documentación OpenAPI 3 + Swagger UI, habilitada solo en DEV (RF-001) |

Precedentes en la misma tabla §2.1: repositorio Maven de Shibboleth (OpenSAML) y Testcontainers 1.21.4 —
dependencias fuera del BOM de Spring Boot gestionadas en el POM padre (`dependencyManagement` +
`<springdoc.version>` en properties) y registradas aquí mediante delta, como exige US-002 (AC-01).

Notas de implementación (US-002):

- `springdoc 2.6.x` es la línea compatible con Spring Boot 3.3.x (la 2.7.x apunta a Boot 3.4).
- La habilitación por ambiente se controla con `monex.docs.swagger-ui.enabled` (default `false`,
  `DocsProperties`) cableada a `springdoc.api-docs.enabled` / `springdoc.swagger-ui.enabled`;
  `application.yml` la deshabilita y qa/prod heredan ese estado (404 real en ambos ambientes).
- `SecurityConfig` añade `permitAll` para `/swagger-ui/**`, `/swagger-ui.html` y `/v3/api-docs/**`
  sin modificar las reglas de actuator ni la exigencia de JWT en `/api/v1/internal/**`.
- `GlobalExceptionHandler` mapea `NoResourceFoundException` a 404 para que las rutas de documentación
  deshabilitada respondan 404 real y no el 500 del catch-all.
