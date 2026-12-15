# Proposal — CHG-20261215-001 (US-003)

## Contexto

El módulo `auth-service` (Monex — Login Centralizado Único) tiene arranque y cadena de seguridad desde la plantilla
base (US-001) y documentación OpenAPI 3 (US-002), pero **todavía no expone ningún endpoint de login**: el contrato de
API de `specs/architecture` §15.2 (`POST /api/v1/auth/{application_id}/login`) pertenece a F1/F3, cuando existan el
catálogo real (`ApplicationRegistry`), el enrutamiento (`AuthenticationRouter`) y los adaptadores de Entra ID y WSO2.

Durante el desarrollo de esas fases aparece una necesidad práctica: **poder ejercitar el contrato HTTP de la fachada
(rutas, JSON, sobre de error, correlación) antes de que exista la autenticación real**, sin montar Entra ID, WSO2 ni
ninguna API externa, y sin exigir secretos nuevos.

## Objetivo

Entregar un endpoint **stub** de login, deliberadamente fuera del contrato público (§15.2), que:

- reciba `id` y `app` con validación básica;
- devuelva un JSON de prueba con los valores recibidos y un estado simulado de autenticación en construcción;
- no llame a Entra ID, WSO2, la base de datos ni el registro de auditoría;
- sea invocable en `dev` sin credencial (ni JWT, ni secretos nuevos);
- exista **solo en `dev`**: deshabilitado por defecto, con 404 real en `qa`/`prod`.

## Por qué un stub y no el login real

El login real (RF-001 + RF-006 + RF-007) exige el catálogo de aplicaciones, el enrutamiento por canal y los adaptadores
de proveedor, además de secretos de Entra ID y WSO2. Entregarlo ahora obligaría a:

1. introducir dependencias que la arquitectura de `specs/modules` reserva a F1/F3;
2. exigir secretos nuevos en los perfiles, contra la regla de fail-fast (`specs/modules` 3.4.1) y RNF-001;
3. congelar el contrato definitivo (`specs/architecture` §15.4) antes de que exista emisión de tokens real.

El stub evita las tres cosas y, al ser explícito en su ruta (`/api/v1/stub/**`) y en su respuesta
(`status = STUB_IN_CONSTRUCTION`), no se confunde con el endpoint definitivo, que se retirará al completar F1/F3.

## Alcance

**Incluye**
- `POST /api/v1/stub/login` en `auth-service`, con DTO de entrada validado y DTO de respuesta.
- Propiedad `monex.stub.login.enabled` (habilita el endpoint) y `monex.stub.standalone` (permite arranque sin base de
  datos ni secretos, solo en `dev`).
- `permitAll` de `/api/v1/stub/**` en `SecurityConfig` (la ruta interna sigue exigiendo JWT).
- Pruebas: endpoint, validación, seguridad, ausencia de dependencias externas y estado por ambiente.
- Documentación en `docs/configuration-contract.md` y `docs/runbook-local.md`.

**Fuera de alcance**
- Emisión de tokens, `claims`, `jti` o cualquier forma de sobre §15.4.
- Consulta del catálogo, resolución del canal o validación de la aplicación contra el registro.
- Integración real con Entra ID, WSO2, WireMock o Testcontainers para este endpoint.
- Cambios en el contrato público §15.2 y en el árbol de paquetes documentado en `specs/architecture` §3.

## Riesgos

| Riesgo | Mitigación |
|---|---|
| Que el stub se confunda con el login real | Ruta bajo `/api/v1/stub/**`, respuesta con `status = STUB_IN_CONSTRUCTION` y `authenticated = false`, y nota de retirada en la historia. |
| Que la ruta pública debilite la seguridad | Solo `/api/v1/stub/**`; `/api/v1/internal/**` sigue `authenticated`; el endpoint no existe en `qa`/`prod` (404 real). |
| Que exija secretos nuevos | No se toca `monex.secrets.required` de ningún perfil; el endpoint no resuelve ningún secreto. |
| Que el arranque local siga bloqueado por la base de datos | Modo `monex.stub.standalone` en `dev`: sin datasource, sin Flyway y sin exigido de secretos. |
| Que el stub sobreviva a la autenticación real | El cambio queda atado a F1/F3: se retira cuando exista `POST /api/v1/auth/{application_id}/login`. |
