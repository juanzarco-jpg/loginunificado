# loginunificado

**Monex — Login Centralizado Único.** Módulo Authenticator: microservicio fachada con enrutamiento
inteligente sobre Azure Red Hat OpenShift (ARO), con enrutamiento a Microsoft Entra ID (internos, MFA
y JWT) y WSO2 vía enlace privado Axtel (externos).

## Módulos del monorepo

| Directorio | Módulo | Estado |
|---|---|---|
| `auth-service/` | Microservicio fachada (M0..M6) | F0 implementada |
| `auth-admin-ui/` | Administración del catálogo y auditoría (M7) | pendiente (OQ-004) |
| `auth-consumer/` | SDK cliente + microfront de login (M8) | pendiente (OQ-004) |
| `database/` | Migraciones Flyway (esquemas `registry` y `audit`) | entregada |
| `deploy/` | Manifiestos declarativos de ARO | entregada |
| `docs/` | Documentación de la plantilla | entregada |

## Inicio rápido

Requisitos: JDK 21 (`JAVA_HOME`) y, para las pruebas de integración, Docker.

```bash
# Build completo (estilo + unitarias + IT + cobertura)
./mvnw clean verify

# Build sin Docker
./mvnw -Pskip-it clean verify

# Arranque local (el perfil es obligatorio: dev | qa | prod)
SPRING_PROFILES_ACTIVE=dev ./mvnw -pl auth-service spring-boot:run
```

- `GET /actuator/health` → `{"status":"UP"}`
- `GET /api/v1/internal/ping` → 401 sin token, 200 con JWT válido.
- Sin `SPRING_PROFILES_ACTIVE` el arranque aborta con mensaje explícito.

## Seguridad

- El repositorio **no contiene secretos**: la configuración solo lleva referencias
  (`*-secret-ref`) a OpenShift Secrets (RNF-001, DEC-004). Detalle: `docs/secrets.md`.
- La cadena de seguridad (resource server JWT, JWKS por ambiente, correlación) está descrita en
  `docs/architecture.md`; el contrato `monex.*` por ambiente, en
  `docs/configuration-contract.md`; el runbook, en `docs/runbook-local.md`.

## Calidad

`./mvnw clean verify` ejecuta: Spotless + Checkstyle (fase `validate`), pruebas unitarias,
pruebas de integración (Failsafe + Testcontainers/WireMock) y cobertura JaCoCo (80% líneas /
70% ramas). El escaneo OWASP de dependencias corre con `-Psecurity-scan` (requiere `NVD_API_KEY`;
falla con hallazgos CVSS ≥ 7). CI en `.github/workflows/build.yml`.

## Documentación de especificación

La fuente normativa está en `.devspace/specs/` (`product`, `architecture`, `modules`). El change
activo y su trazabilidad están en `.devspace/changes/CHG-20261211-001/`.
