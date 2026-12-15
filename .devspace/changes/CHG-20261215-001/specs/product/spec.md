# Product Delta - CHG-20261215-001 (US-003)

## ADDED Requirements

- functional: La fachada de autenticación expone un endpoint **de andamiaje** `POST /api/v1/stub/login` para permitir
  ejercitar el contrato HTTP (ruta, JSON de entrada y salida, sobre de error, cabecera `X-Correlation-Id`) antes de que
  exista la autenticación real con Microsoft Entra ID y WSO2. El endpoint es deliberadamente stub: no autentica, no emite
  tokens y no consulta el catálogo de aplicaciones. Está disponible **únicamente en el perfil `dev`**; en `qa` y `prod` la
  ruta no existe y responde 404.
- functional: La respuesta del endpoint stub comunica de forma explícita su naturaleza provisional: `status =
  STUB_IN_CONSTRUCTION` y `authenticated = false`, con los valores de entrada recibidos y un mensaje que indica que la
  autenticación real todavía no está implementada. No simula una sesión ni un token.
- non_functional: El endpoint no introduce requisitos de credenciales nuevas ni llamadas a sistemas externos: no requiere
  secretos de Entra ID ni de WSO2, no contacta APIs externas y no necesita base de datos para responder.

## MODIFIED Requirements

- Ninguna. No se altera el contrato público de autenticación de `specs/architecture` §15.2 ni el comportamiento de los
  endpoints existentes.
