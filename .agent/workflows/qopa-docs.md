---
description: Actualiza documentación incremental de DevSpace usando spec, changes y trazabilidad.
---

Objetivo
- Mantener documentación útil, concisa y alineada al change activo o al estado base del proyecto.

Entradas mínimas
- `load-qopa-context`
- `.devspace/specs/*`
- `project-spec.json`
- archivos del change activo
- `.devspace/docs/*`
- `.devspace/traceability/index.json`

Reglas
1. No duplicar contenido ya reflejado en `proposal`, `design`, `plan` o `progress`.
2. Documentar deltas relevantes y decisiones efectivas.
3. Basarse en evidencia de código, pruebas y trazabilidad.
4. Si el change sigue abierto, documentar estado parcial como tal.
5. Si el change fue archivado, documentar como hecho consolidado.

Salida esperada
- Secciones o documentos actualizados.
- Referencias al change o a las historias impactadas.
- Pendientes documentales si faltan pruebas o verificación.
