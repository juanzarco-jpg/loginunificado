# Design — CHG-20261215-001 (US-003)

## 1. Decisión de ruta y paquetes

**Ruta:** `POST /api/v1/stub/login`.

El prefijo `/api/v1` cumple la convención de `specs/architecture` §15.1. El segmento `stub` aísla el endpoint del
contrato público §15.2 (`/api/v1/auth/{application_id}/login`), de modo que ninguna implementación posterior del login
real colisione con él ni pueda confundirse.

**Paquetes** (dentro de `web/`, que `specs/architecture` §3 define como *superficie HTTP (RF-001)*):

| Archivo | Rol |
|---|---|
| `web/StubLoginController.java` | Endpoint; valida la entrada y compone la respuesta. |
| `web/StubLoginRequest.java` | DTO de entrada (`id`, `app`) con Bean Validation. |
| `web/StubLoginResponse.java` | DTO de salida con el estado simulado. |

El DTO **no** va en `common/dto`: ese paquete es de tipado global compartido por routing y adaptadores
(`specs/modules` 3.1), y un tipo ligado a un endpoint de andamiaje no debe exponerse como contrato compartido. La regla de
frontera de paquetes (`PackageBoundaryArchitectureTest`) no exige cambios: `web/` ya existe y no es un paquete "puro".

## 2. Contrato de entrada y salida

### 2.1 Entrada

```json
{ "id": "req-001", "app": "banca-personas" }
```

| Campo | Regla | Origen de la regla |
|---|---|---|
| `id` | obligatorio, no vacío, 1–64 caracteres | Validación básica de esta historia |
| `app` | obligatorio, formato canónico de `application_id` (`^[a-z0-9][a-z0-9-]{2,63}$`) | `ApplicationIdValidator.FORMAT` (`common/validation`) |

`app` respeta el **formato canónico ya definido** por `ApplicationIdValidator`. Como los atributos de una anotación Java
requieren una expresión constante de compilación, `@Pattern` usa el literal case-insensitive equivalente al patrón
canónico; `StubLoginRequestTest` compara ambos para impedir que diverjan (una sola regla, specs/modules 3.2). La
normalización a minúsculas la hace `ApplicationIdValidator.normalize(...)` en el controlador, no el DTO.

Un dato importante: `ApplicationIdValidator.normalize` devuelve `Optional.empty()` para valores que no cumplen el
formato. Como `@Pattern` ya rechaza esos casos con 400 antes de llegar al controlador, el `orElseThrow` del controlador
es una salvaguarda, no el camino normal.

### 2.2 Salida

```json
{
  "status": "STUB_IN_CONSTRUCTION",
  "authenticated": false,
  "message": "Login simulado: la autenticación real (Entra ID / WSO2) todavía no está implementada.",
  "received": { "id": "req-001", "app": "banca-personas" },
  "applicationId": "banca-personas",
  "correlationId": "6f1c...",
  "timestamp": "2026-12-15T17:40:00Z"
}
```

Decisiones:

- **No se emite token, `claims` ni `jti`**: no hay identidad autenticada, así que no se puede construir el sobre de
  `specs/architecture` §15.4 sin mentir. AC-02 lo prohíbe explícitamente.
- **`applicationId` normalizado** se devuelve aparte del `received.app` crudo: muestra el valor canónico que usaría el
  catálogo y evidencia que la normalización ocurrió.
- **`correlationId`** se toma del `RequestContext` que ya publica `RequestContextFilter`; el controlador lee el contexto
  con `RequestContextProvider` (el mismo punto de lectura que usa `GlobalExceptionHandler`), de modo que el endpoint no
  depende del framework web para la correlación y la cabecera `X-Correlation-Id` sigue siendo la fuente de verdad.

### 2.3 Errores

La validación fallida produce `MethodArgumentNotValidException`, que `GlobalExceptionHandler` ya mapea a **HTTP 400** con
el sobre común de §15.5 y `ErrorCode.VALIDATION_ERROR`. Por tanto el controlador **no construye respuestas de error**:
regla de `specs/architecture` §7.

## 3. Sin dependencias externas (AC-03)

El controlador **no inyecta** `ApplicationRegistry`, `IdentityProvider` (ni `entra`/`wso2`), `TokenService`, `AuditRecorder`
ni ningún repositorio. Solo depende de `RequestContextProvider` y de `ApplicationIdValidator`, ambos locales.

Esto tiene una consecuencia útil: el endpoint funciona aunque no exista base de datos, porque no la consulta. El test de
frontera de paquetes (`PackageBoundaryArchitectureTest`) sigue verde porque `web/` puede referenciar `common/`, y el
adaptador `EntraIdProvider`/`Wso2Provider` no se referencia desde fuera de su módulo.

No se añade ningún secreto a `monex.secrets.required` en ningún perfil.

## 4. Habilitación por ambiente (AC-05)

Dos propiedades nuevas en `config/StubProperties` (`@ConfigurationProperties(prefix = "monex.stub")`):

| Propiedad | Base | `dev` | `qa` / `prod` | Efecto |
|---|---|---|---|---|
| `monex.stub.login.enabled` | `false` | `true` | heredan `false` | Registra o no el controlador stub. |
| `monex.stub.standalone` | `false` | `false` (opt-in por variable de entorno) | heredan `false` | Permite arrancar sin base de datos ni secretos. |

El controlador se anota con `@ConditionalOnProperty(prefix = "monex.stub.login", name = "enabled", havingValue = "true")`:
con la propiedad deshabilitada **el bean no existe** y la ruta responde **404 real** (no una respuesta simulada), que
`GlobalExceptionHandler` ya mapea a 404 mediante `NoResourceFoundException` (mecanismo introducido en US-002).

`monex.stub.standalone` (opt-in, por defecto `false` incluso en `dev`) desactiva la base de datos y el exigido de secretos
**solo cuando se pide explícitamente**, para no cambiar el comportamiento por defecto del perfil `dev`:

- `RegistryDataSourceConfig` deja de crear el `DataSource`; `StubStandaloneEnvironmentPostProcessor` excluye auto-configs JDBC/Flyway/JPA → sin conexión a PostgreSQL ni repositorios JPA.
- `EnvironmentProfileValidator` omite la exigencia de `monex.secrets.required` → sin archivos de secreto ni variables
  `MONEX_SECRET_*`.

Ambos cambios son opt-in por defecto, con lo que el perfil `dev` conserva hoy su comportamiento (arranque con base de
datos y secretos) salvo que se pida el modo standalone. Esto responde a la exigencia de que el endpoint sea invocable en
local "sin quedar bloqueado por error de configuración": el bloqueo real en local no era el JWT sino la base de datos y
los secretos.

## 5. Cadena de seguridad (AC-04)

En `SecurityConfig`, una regla `permitAll` para `/api/v1/stub/**`, situada **antes** de `anyRequest().authenticated()`:

```java
.requestMatchers("/api/v1/stub/**").permitAll()
```

- El endpoint responde **sin JWT**.
- `/api/v1/internal/**` sigue `authenticated()`: no se relaja ninguna regla previa (AC-04).
- El `permitAll` de las rutas de documentación (US-002) no se toca.

Además, la ruta es inocua por construcción: no acepta credenciales ni ejecuta acciones, y no existe fuera de `dev`.

## 6. Propiedades tipadas

`config/StubProperties` sigue el patrón de `config/DocsProperties` (`@ConfigurationProperties` + clase anidada). `config`
está excluido de la cobertura de JaCoCo (`**/config/**` en `auth-service/pom.xml`), igual que el resto de propiedades.

## 7. Pruebas

| Prueba | Tipo | Qué acredita |
|---|---|---|
| `StubLoginEndpointIT` | integración (Spring Boot + `TestRestTemplate`) | 200 con el JSON simulado, `received` con los valores recibidos, `applicationId` normalizado, `correlationId` presente; 400 por `id` vacío y por `app` con formato inválido; el `X-Correlation-Id` se propaga. |
| `StubLoginDisabledIT` | integración | Con `monex.stub.login.enabled=false` la ruta responde **404 real** (no un stub). |
| `StubLoginSecurityIT` | integración (`@WebMvcTest`, patrón de `InternalPingSecurityIT`) | La ruta responde 200 **sin token** y `/api/v1/internal/ping` sigue respondiendo 401 sin token. |
| `StubPropertiesTest` | unitaria | Defaults seguros y binding; `enabled=false` en base/qa/prod y `true` solo en dev; standalone omite los secretos obligatorios. |
| `StubLoginRequestTest` | unitaria | Valida `id`/`app` y mantiene el literal `@Pattern` sincronizado con `ApplicationIdValidator.FORMAT`. |
| `StubLoginIsolationTest` | unitaria | Reflexión confirma que controlador/DTO no dependen de proveedores, catálogo, auditoría, persistencia o red. |
| `StubStandaloneIT` | integración | Arranca el contexto completo con standalone, sin DataSource/JPA/secretos, e invoca el stub sin JWT. |

Las pruebas de integración de contexto completo usan el mismo patrón de secretos que `OpenApiDocumentationIT` (archivos
temporales con y sin sufijo de ambiente) para que el arranque no dependa del entorno del desarrollador.

## 8. Alternativas descartadas

| Alternativa | Motivo del descarte |
|---|---|
| `GET /api/v1/auth/{application_id}/login` con cuerpo | El contrato §15.2 reserva esa ruta al login real y fija `GET`; un stub en la misma ruta bloquearía la implementación definitiva. |
| Endpoint en `common/dto` | `common/dto` es tipado global compartido; ensuciaría un contrato transversal con un tipo de andamiaje. |
| Consultar el catálogo para validar `app` | Exigiría la base de datos y el registro de aplicaciones, y ningún secreto nuevo, pero ata el stub a F1/F6 y a la disponibilidad de PostgreSQL. |
| Devolver un token falso | El sobre de §15.4 exige identidad autenticada; un token simulado sería un token que ningún verificador puede validar y que confusionaría a los integradores. |
| Desactivar la base de datos por defecto en `dev` | Cambiaría el comportamiento por defecto del perfil `dev` (y rompería las ITs existentes que arrancan con Testcontainers). Se resuelve con `monex.stub.standalone` opt-in. |
