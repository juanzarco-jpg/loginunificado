# Runbook local — plantilla del módulo Authenticator

## Requisitos

- JDK 21 (LTS) en `JAVA_HOME` (se usó OpenJDK 21.0.7 durante la implementación).
- Docker **solo** para las pruebas de integración con Testcontainers (`*IT`).
- Sin Maven instalado: el wrapper descarga Maven 3.9.9 (con SHA-256 verificado) en la primera
  ejecución.

## Build y pruebas

```bash
# Build completo con pruebas unitarias, estilo, cobertura e IT (requiere Docker)
./mvnw clean verify

# Build sin Docker (omite las pruebas de integración)
./mvnw -Pskip-it clean verify

# Solo compilación
./mvnw clean compile

# Reformatear el código con Spotless (el build valida el formato en la fase validate)
./mvnw spotless:apply

# Escaneo OWASP de dependencias (requiere NVD_API_KEY; falla con CVSS >= 7)
NVD_API_KEY=... ./mvnw -Psecurity-scan verify
```

En Windows (`cmd.exe`): `mvnw.cmd clean verify` con `JAVA_HOME` apuntando al JDK 21.

En Linux/macOS, tras clonar, da permiso de ejecucion al wrapper una sola vez si git no lo conserva
(el archivo se creo en Windows):

```bash
chmod +x mvnw   # o: git update-index --chmod=+x mvnw antes de commit
```

El CI usa `bash mvnw`, que funciona sin el bit de ejecucion.

## Arranque local (perfil dev)

```bash
export SPRING_PROFILES_ACTIVE=dev
./mvnw -pl auth-service spring-boot:run
```

- Health: `GET http://localhost:8080/actuator/health` → `{"status":"UP"}`.
- Ruta protegida de prueba: `GET /api/v1/internal/ping` (401 sin token; 200 con JWT válido).
- Correlación: la respuesta siempre lleva `X-Correlation-Id`.
- Sin `SPRING_PROFILES_ACTIVE` el arranque aborta con mensaje explícito (perfiles admitidos:
  `dev, qa, prod`).
- Los secretos obligatorios del perfil (`monex.secrets.required`) deben existir como archivos en
  `monex.secrets.mount-root` o como variables `MONEX_SECRET_*`; si falta alguno, el arranque aborta.

## Stub de login (solo perfil dev)

Con `SPRING_PROFILES_ACTIVE=dev` el endpoint de andamiaje `POST /api/v1/stub/login` (US-003) está
habilitado y es invocable sin credencial:

```bash
curl -X POST http://localhost:8080/api/v1/stub/login \
  -H "Content-Type: application/json" \
  -H "X-Correlation-Id: demo-001" \
  -d '{"id":"req-001","app":"banca-personas"}'
```

- Responde `200` con `status=STUB_IN_CONSTRUCTION`, `authenticated=false`, los valores recibidos,
  el `applicationId` normalizado y el `correlationId`; no emite token ni simula sesión.
- Entrada inválida → `400` con el sobre común (`error=VALIDATION_ERROR`).
- En `qa`/`prod` la bandera `monex.stub.login.enabled` hereda `false` de la base: el controlador no
  se registra y la ruta responde **404 real**.
- El endpoint es de andamiaje: se retira cuando exista el login real
  `POST /api/v1/auth/{application_id}/login` (F1/F3).

### Arranque sin base de datos ni secretos (modo standalone)

Para levantar el proceso en local sin PostgreSQL, sin Flyway/JPA y sin exigir
`monex.secrets.required`:

```bash
export SPRING_PROFILES_ACTIVE=dev
export MONEX_STUB_STANDALONE=true
./mvnw -pl auth-service spring-boot:run
```

- El modo es opt-in (`monex.stub.standalone`, default `false` incluso en dev): activarlo queda
  registrado en el log y omite la exigencia de secretos (`EnvironmentProfileValidator`).
- Solo para desarrollo local: nunca se activa en ambientes desplegados.

### Swagger UI (solo perfil dev)

Con `SPRING_PROFILES_ACTIVE=dev` y el arranque de arriba:

```bash
./mvnw -pl auth-service spring-boot:run
```

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- Contrato OpenAPI 3: `http://localhost:8080/v3/api-docs`

En `qa`/`prod` la documentación está deshabilitada (`monex.docs.swagger-ui.enabled=false`, heredado de la
base) y ambas rutas responden 404; `/api/v1/internal/**` sigue exigiendo JWT.

## Estructura de pruebas

| Tipo | Patrón | Ejecutor |
|---|---|---|
| Unitarias | `*Test.java` | Surefire (`mvnw test`) |
| Integración | `*IT.java` | Failsafe (`mvnw verify`; `@Tag("integration")`) |
| Placeholders RF | `@Tag("placeholder")` | Excluidos de Failsafe; documentan CS-03 |

## Problemas frecuentes

- **`InvalidPathException` al resolver un secreto en Windows**: `PlaceholderSecretResolver` acepta
  rutas absolutas de Windows y POSIX; usa una ruta existente o el prefijo `MONEX_SECRET_`.
- **`Flyway` no encuentra las migraciones en IT**: las pruebas de Testcontainers usan
  `filesystem:../database` porque se ejecutan dentro del módulo `auth-service`.
- **Arranque standalone falla con `InvalidDataAccessResourceUsageException` o pide DataSource**:
  verifica que la variable sea exactamente `MONEX_STUB_STANDALONE=true` (relajación
  `monex.stub.standalone`); `StubStandaloneEnvironmentPostProcessor` excluye de forma condicional
  los auto-configs de JDBC/Flyway/JPA solo con esa bandera.
- **OpenSAML no resuelve**: es normal fuera de este repo; el POM padre ya declara el repositorio de
  Shibboleth.
