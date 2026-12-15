# Delta de arquitectura — CHG-20261215-001 (US-003)

## MODIFIED Requirements

- tech_stack: Sin dependencias nuevas. El cambio no añade artefactos al POM padre ni a `auth-service/pom.xml`; usa
  únicamente `spring-boot-starter-web`, `spring-boot-starter-validation` y `spring-boot-starter-security`, ya presentes en
  el stack de §2.1. No requiere entrada nueva en la tabla §2.1.

## ADDED Requirements

- functional: Endpoint de andamiaje `POST /api/v1/stub/login` en `auth-service` (M1, superficie HTTP de §3). Recibe un
  cuerpo JSON con `id` (obligatorio, 1–64 caracteres) y `app` (obligatorio, formato canónico de `application_id` reusando
  `ApplicationIdValidator` de `common/validation`), y responde 200 con un JSON de stub que devuelve los valores recibidos,
  el `applicationId` normalizado, `status = STUB_IN_CONSTRUCTION`, `authenticated = false`, el `correlationId` de la
  solicitud y la marca de tiempo. No emite token, `claims` ni `jti`: no hay identidad autenticada, por lo que no construye
  el sobre de §15.4. Los errores de validación los mapea `GlobalExceptionHandler` al sobre común de §15.5 con
  `VALIDATION_ERROR` y HTTP 400.
- functional: La ruta stub se declara bajo el prefijo `/api/v1/stub/**` y **no** bajo `/api/v1/auth/**`: §15.2 queda
  reservado para el login real por `application_id`, que implementan F1/F3. El endpoint es de andamiaje y se retira cuando
  exista el login definitivo.
- functional: El endpoint no consulta el catálogo de aplicaciones, ni los adaptadores de Entra ID o WSO2, ni el emisor de
  tokens, ni el registro de auditoría, ni la base de datos: no hay llamadas de red ni requisitos de secreto nuevos. La
  regla de imports de §3.2 se mantiene: `web/` referencia `common/`, y los adaptadores de `entra/`/`wso2/` no se
  referencian desde fuera de su módulo.
- functional: La habilitación es por ambiente y segura por defecto. La propiedad `monex.stub.login.enabled` vale `false` en
  la configuración base y en `qa`/`prod` (que la heredan) y `true` solo en `dev`. Con la propiedad deshabilitada el
  controlador no se registra y la ruta responde **404 real**, no una respuesta simulada.
- functional: La propiedad `monex.stub.standalone` (opt-in, `false` por defecto incluso en `dev`) permite arrancar el
  proceso sin `DataSource` (sin Flyway ni JPA) y sin exigir `monex.secrets.required`, de modo que el endpoint stub sea
  invocable en local sin base de datos ni secretos. `StubStandaloneEnvironmentPostProcessor` excluye JDBC, Flyway y JPA
  solo cuando la propiedad es explícitamente `true`; el comportamiento por defecto del perfil `dev` no cambia.
- functional: La ruta `/api/v1/stub/**` está en `permitAll` de `SecurityConfig` y por tanto responde sin credencial. Las
  reglas de seguridad previas no se relajan: `/api/v1/internal/**` sigue `authenticated()` y el `permitAll` de las rutas
  de documentación OpenAPI 3 (US-002) se mantiene intacto.
- non_functional: El corte no relaja el quality gate: `./mvnw clean verify` queda en verde con los umbrales de JaCoCo de
  §7.1 sin modificar (0.80 de líneas y 0.70 de ramas) y los guardianes `PackageBoundaryArchitectureTest` y
  `NoSecretsInRepositoryTest` siguen pasando sin cambios.

## REMOVED Requirements

- Ninguna. El cambio no elimina requisitos del spec: no toca el contrato público §15.2, el árbol de paquetes de §3, la
  tabla de dependencias §2.1 ni los umbrales de §7.1.
