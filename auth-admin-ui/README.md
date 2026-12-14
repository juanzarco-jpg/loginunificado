# auth-admin-ui (M7 — pendiente)

Placeholder del módulo de administración (pantallas de alta/gestión del catálogo de aplicaciones y
consulta de eventos de auditoría). No se implementa en esta fase (F0).

Alcance real pendiente de confirmación del stack en **OQ-004**. Este módulo se construye al final del
orden de fases (specs/modules §6: M7 y M8 dependen de contratos estables de catálogo, token y
auditoría).

Contratos de los que dependerá:
- `ApplicationRegistry` (`com.monex.auth.registry`) para alta/actualización y historial del catálogo.
- `AuditRecorder.query()` (`com.monex.auth.audit`) para la consulta de eventos.
