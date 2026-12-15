# Contrato de configuración `monex.*` por ambiente

Este es el contrato de propiedades de la plantilla (verificado por las pruebas de
`ConfigurationPropertiesValidationTest` y `MultiEnvironmentConfigurationTest`). Ninguna propiedad
contiene secretos: solo referencias a OpenShift Secrets.

## Base (`application.yml`)

| Propiedad | Descripción | Valor base |
|---|---|---|
| `spring.profiles.active` | Perfil de ambiente (obligatorio; nunca se deduce) | `${SPRING_PROFILES_ACTIVE:}` |
| `spring.jpa.hibernate.ddl-auto` | El esquema lo crea Flyway, nunca Hibernate | `validate` |
| `spring.flyway.locations` | Ubicación de las migraciones | `filesystem:database` |
| `spring.flyway.schemas` | Esquemas gestionados | `registry,audit` |
| `server.forward-headers-strategy` | Respeta X-Forwarded-* del WAF | `native` |
| `management.endpoints.web.exposure.include` | Observabilidad | `health,info,prometheus` |
| `monex.secrets.mount-root` | Raíz de secretos montados | `${MONEX_SECRETS_MOUNT_ROOT:/etc/monex/secrets}` |
| `monex.secrets.env-prefix` | Prefijo de variables con secretos | `MONEX_SECRET_` |

## `monex.entra` (M2 — Microsoft Entra ID)

`tenant`, `client-id`, `issuer`, `jwk-set-uri`, `authorization-endpoint`, `token-endpoint`
(obligatorios, JSR-380 `@NotBlank`) y `client-secret-ref` / `client-secret-file` (referencias).

## `monex.wso2` (M3 — WSO2 por Axtel)

`host`, `saml-entity-id`, `saml-idp-sso-url` (obligatorios); `oidc-authorization-endpoint`,
`oidc-token-endpoint`, `service-user`, `service-user-secret-ref` / `service-user-secret-file`;
timeouts `connect-timeout-ms` (≥100) y `read-timeout-ms` (≥100) — PROD endurece a 500/1500 ms.

## `monex.registry` (M6 — Base de Datos Interna)

`schema` (default `registry`), `flyway-enabled`, `datasource.url`, `datasource.username`,
`datasource.password-secret-ref` / `datasource.password-file`, `datasource.max-pool-size`;
además `allowed-redirect-hosts` (allowlist del ambiente) y `allow-http-redirects` (solo DEV).

## `monex.token.signing` (M4 — firma de tokens)

`algorithm` (`RS256|RS384|RS512`, default `RS256`), `key-id`, `issuer`,
`private-key-secret-ref` / `private-key-file`, `default-ttl-seconds` (default 900).

## `monex.audit` (M5 — auditoría)

`schema` (default `audit`), `enabled` (default true), `max-retries` (default 5, CB-11),
`retention-days` (default 365; destino definitivo en OQ-006).

## `monex.secrets` (M0 — resolución)

`mount-root`, `env-prefix`, `default-mode` (`FILE`|`ENV`) y `required` (mapa
`descripción → referencia`). Si un secreto de `required` no resuelve al arrancar, el proceso aborta
con mensaje explícito.

## `monex.security` (resource server)

`jwk-set-uri` (obligatorio), `issuer` (opcional: activa la validación de `iss`),
`clock-skew-seconds` (default 60).

## `monex.docs` (documentación OpenAPI 3 — US-002)

| Propiedad | Base | `dev` | `qa` / `prod` |
|---|---|---|---|
| `monex.docs.swagger-ui.enabled` | `false` | `true` | heredan `false` de la base |
| `springdoc.api-docs.enabled` | `false` | `true` | heredan `false` de la base |
| `springdoc.swagger-ui.enabled` | `false` | `true` | heredan `false` de la base |

La bandera de intención es `monex.docs.swagger-ui.enabled` (`DocsProperties`, default `false`); las claves
`springdoc.*` reproducen la misma decisión para que el 404 en qa/prod sea real y no solo la ausencia de la
interfaz. `SecurityConfig` permite `/swagger-ui/**`, `/swagger-ui.html` y `/v3/api-docs/**` con `permitAll`
solo mientras el recurso exista; con las claves deshabilitadas ambas rutas responden 404 y las reglas de
`/api/v1/internal/**` (JWT) y de actuator no cambian.

## `monex.stub` (stub de login de andamiaje — US-003)

| Propiedad | Base | `dev` | `qa` / `prod` |
|---|---|---|---|
| `monex.stub.login.enabled` | `false` | `true` | heredan `false` de la base |
| `monex.stub.standalone` | `false` | `false` (opt-in por variable) | `false` |

La bandera de intención es `monex.stub.login.enabled` (`StubProperties`, default `false`): con la bandera
deshabilitada el controlador no se registra y `POST /api/v1/stub/login` responde 404 real, nunca una respuesta
simulada. El modo `monex.stub.standalone` es un opt-in de desarrollo local: `StubStandaloneEnvironmentPostProcessor`
excluye DataSource/Flyway/JPA y `EnvironmentProfileValidator` omite secretos obligatorios; ambos comportamientos
requieren la bandera explícita `true` y no cambian la configuración de ambientes desplegados.

Variables de entorno de la terminal: `SPRING_PROFILES_ACTIVE` (perfil obligatorio) y `MONEX_STUB_STANDALONE` /
`MONEX_STUB_LOGIN_ENABLED` — el prefijo relajado `MONEX_STUB_*` existe por conveniencia del arranque local; NO
sustituye al contrato de secretos `MONEX_SECRET_*` (RNF-001) y no debe usarse para secretos.

## Perfiles

| Ambiente | IdP interno | IdP externo | http en redirects | Fuente de verdad |
|---|---|---|---|---|
| `dev` | `monex-dev` | `wso2-dev.axtel.internal` | sí | `application-dev.yml` |
| `qa` | `monex-qa` | `wso2-qa.axtel.internal` | no | `application-qa.yml` |
| `prod` | `monex-prod` | `wso2.axtel.internal` | no | `application-prod.yml` (+ ConfigMap ARO) |
