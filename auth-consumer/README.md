# auth-consumer (M8 — pendiente)

Placeholder del componente consumidor: SDK cliente para las aplicaciones del namespace
`authenticator` (banca, fx, trader, fx-admin) y microfront federado de login. No se implementa en
esta fase (F0).

Alcance real pendiente de confirmación del stack en **OQ-004**. Se construye al final del orden de
fases (specs/modules §6: M7 y M8 dependen de contratos estables de catálogo, token y auditoría).

Contratos de los que dependerá:
- Flujo de autenticación de la fachada (RF-001, `IdentityProvider` de `com.monex.auth.routing`).
- Verificación de tokens con el JWKS publicado por la fachada (`monex.security.jwk-set-uri`).
- Propagación de `X-Correlation-Id` en cada llamada.
