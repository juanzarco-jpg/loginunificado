# Modules Delta - CHG-20261215-001 (US-003)

## MODIFIED Modules

- M1 — `auth` (fachada y enrutamiento por `application_id`): incorpora el endpoint de andamiaje
  `POST /api/v1/stub/login` (`web/StubLoginController`, `web/StubLoginRequest`, `web/StubLoginResponse`). El controlador se
  registra solo con `monex.stub.login.enabled=true` (perfil `dev`), no inyecta el catálogo, los adaptadores de proveedor,
  el emisor de tokens ni el registro de auditoría, y no consulta la base de datos. Se retira cuando exista el login real
  de §15.2 (F1/F3).
- M0 — configuración multi-ambiente: incorpora `config/StubProperties` (`monex.stub.login.enabled`,
  `monex.stub.standalone`) y el modo standalone opt-in, que permite arrancar sin `DataSource` y sin exigir
  `monex.secrets.required` para poder invocar el stub en local.

## ADDED Modules

- Ninguno. El cambio no introduce módulos nuevos del roadmap: reutiliza M0 (configuración) y M1 (superficie HTTP).
