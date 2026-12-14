# Pruebas E2E (F7 — fuera del alcance de la HU actual)

Este directorio esta reservado para las pruebas E2E definidas en `specs/architecture` §6.3
(F7, pendiente de OQ-007) y en el alcance de la HU actual como excluido explicitamente
(`out_of_scope`: "Pruebas E2E de navegador, de estres y rendimiento (F7)").

La calidad de la plantilla se cubre con:

- Pruebas unitarias (`*Test.java`, Surefire).
- Pruebas de integracion (`*IT.java`, Failsafe + Testcontainers/WireMock).
- Validaciones de arquitectura (`PackageBoundaryArchitectureTest`).
- Validaciones de despliegue (`DeployManifestsTest`).

Cuando F7 arranque, aqui viviran los escenarios E2E del flujo de autenticacion completo
(RF-001..RF-008), con sus credenciales de prueba referenciadas por secreto y nunca versionadas.
