# Modules Spec — Monex Login Centralizado Único (Fase 1)

Fuente: `assets/Propuesta Monex Login Centralizado - Version Equipo (1).pdf`. Catálogo de módulos y contratos: este spec; detalle técnico de implementación: `specs/architecture`. Los módulos M1..M6 corresponden a los componentes del documento (§2): "Microservicio Gestor (auth)", "Módulo de Identidad Interna (entra-id-auth)", "Módulo de Identidad Externa (wso2-auth)", "Base de Datos Interna de Aplicaciones", "Módulo de Administración UI (auth-admin-ui)", más el "componente consumidor auth-consumer" y el "Módulo de registro centralizado de eventos".

> **Asset:** [Arquitectura 1.png](../../../assets/Arquitectura%201.png) — diagrama técnico (`auth-app`) del Anexo A de §9: namespace `authenticator` con sus componentes y los namespaces de aplicaciones cliente; base para el catálogo de módulos y su orden de implementación. Precedencia: el documento manda.
> **Asset:** [Arquitectura 2.png](../../../assets/Arquitectura%202.png) — diagrama complementario de componentes y flujo de autenticación; base para las fronteras entre M2 (`entra-id-auth`) y M3 (`wso2-auth`) y para la separación UI/lógica de M7 y M8. Precedencia: el documento manda.
> **Asset:** [Propuesta Monex Login Centralizado - Version Equipo (1).pdf](../../../assets/Propuesta%20Monex%20Login%20Centralizado%20-%20Version%20Equipo%20%281%29.pdf) — documento fuente de la Fase 1; origen de los componentes del namespace `authenticator` y del componente consumidor. Precedencia: el documento manda.

## 1. Catálogo de módulos

Cada módulo tiene **una responsabilidad única**. El orden es de implementación: **M0 Fundación primero**, porque define tipado global, validaciones compartidas, contratos de integración y conexiones centrales que todos los demás consumen.

| Id | Módulo | Responsabilidad única | Componente del documento | Requisitos que cubre |
|---|---|---|---|---|
| **M0** | **Fundación** | Configuración multi-ambiente, seguridad base, contratos comunes (DTOs, errores, correlación), conexión a la Base de Datos Interna y resolución de secretos de OpenShift. | Base común de los componentes del namespace `authenticator` | RNF-001, RNF-005, RNF-006 |
| **M1** | **`auth`** — Gestor / fachada | Recibir las solicitudes de autenticación de las apps cliente, resolver el canal por `application_id`, invocar al proveedor y devolver el token. | "Microservicio Gestor (auth)" | RF-001, RF-002, RF-006, RF-007, RF-008 |
| **M2** | **`entra-id-auth`** — Identidad interna | Orquestar la autenticación de colaboradores internos con Microsoft Entra ID: OIDC nativo, redirección a las pantallas de Microsoft, MFA nativo. | "Módulo de Identidad Interna (entra-id-auth)" | RF-002, RF-006 |
| **M3** | **`wso2-auth`** — Identidad externa | Orquestar la autenticación de clientes externos contra WSO2 on-premise por Axtel: SAML 2.0, Client Credentials, PKCS12, OIDC. | "Módulo de Identidad Externa (wso2-auth)" | RF-002, RF-007 |
| **M4** | **`token-service`** | Normalizar, intercambiar, emitir y **verificar** tokens (JWT) firmados. | Mecanismos de "transformación, intercambio y emisión de tokens normalizados" (§4.2) | RF-003, RF-004 |
| **M5** | **`audit`** — Registro centralizado | Capturar y almacenar centralizadamente los eventos y transacciones de seguridad para trazabilidad y control. | "registro centralizado de eventos y transacciones de seguridad" (§4.2, §4.3-3) | RF-005 |
| **M6** | **`app-registry`** — Base de Datos Interna de Aplicaciones | Administrar la matriz de aplicaciones autorizadas: `application_id`, llaves, secretos (referencias), URIs de retorno y canal de autenticación. | "Base de Datos Interna de Aplicaciones" | RF-001, RF-005, RNF-001 |
| **M7** | **`auth-admin-ui`** — Administración | Pantalla para que operaciones registre y actualice los parámetros de las aplicaciones, protegida por roles/claims de Entra ID. | "Módulo de Administración UI (auth-admin-ui)" | RF-005, RF-008, RNF-003 |
| **M8** | **`auth-consumer`** — Componente consumidor | Librería cliente unificada y microfront de login desacoplado que ocultan Entra ID/WSO2 a las apps cliente. | "la librería cliente auth-consumer" + "Microfront de Login Desacoplado" | RF-008, RF-001 |

### 1.1 Mapa de responsabilidades (frontera técnica vs. comercial)

| Módulo | Frontera técnica (qué sabe hacer) | Frontera de negocio (de quién es) | Lo que **no** debe hacer |
|---|---|---|---|
| M0 | Configuración, seguridad de plataforma, contratos, persistencia base | Plataforma Monex | No conoce reglas de enrutamiento ni proveedores |
| M1 | Enrutamiento y orquestación de la solicitud de autenticación | Motor de SSO del Authenticator | No implementa protocolos de IdP ni persiste el catálogo |
| M2 | OIDC nativo + MFA de Microsoft | Identidad interna de Monex | No crea pantallas propias de login/MFA |
| M3 | SAML 2.0 / CC / PKCS12 / OIDC contra WSO2 | Identidad externa (WSO2 on-premise) | No reconfigura WSO2 ni expone su red |
| M4 | Tokens: firmar, verificar, normalizar | Emisor de tokens de Monex | No decide a qué proveedor enrutar |
| M5 | Registro de auditoría | Control y trazabilidad de seguridad | No decide políticas de autenticación |
| M6 | Catálogo de aplicaciones autorizadas | Gestión de aplicativos de Monex | No guarda valores de secretos en claro |
| M7 | Interfaz de administración del catálogo | Operación de Monex | No administra usuarios, roles corporativos ni directorios |
| M8 | Consumo unificado y microfront de login | Adopción en apps cliente | No habla SAML/PKCS12/OIDC crudo contra los IdP |

## 2. Separación de conceptos (SoC)

Se distinguen dos familias de módulos que **no deben mezclarse**:

| Familia | Módulos | Naturaleza | Regla |
|---|---|---|---|
| **Interfaz / capa visual y estados de presentación** | M7 (`auth-admin-ui`), M8 (microfront de login) | Presentación, interacción del usuario, estado de sesión en el navegador, navegación | No contienen reglas de enrutamiento, validación de tokens ni acceso directo a la base interna. Hablan **solo** con las APIs de M1/M6 mediante los contratos de §4. |
| **Lógica pura / dominio técnico** | `common/dto` (M0), `routing` (M1), `token/model` (M4) | Entidades, reglas de decisión, tipos, transformaciones | Sin anotaciones de persistencia, sin acceso a red, sin variables de entorno, sin dependencia del framework web. Se prueban sin contexto de Spring. |
| **Adaptadores de infraestructura** | M2, M3, M4 (parte I/O), M5, M6 | Conectividad con IdP, base de datos, auditoría | Dependen de la lógica pura; nunca al revés. |
| **Composición** | M1 (`web`, `routing`) | Une las piezas y expone la superficie HTTP | No reimplementa lógica de los adaptadores. |

Reglas de SoC aplicadas:

1. **La lógica de decisión del enrutamiento vive en `routing/`** (M1), no en el controlador ni en los adaptadores de IdP.
2. **La normalización de claims vive en `token/`** (M4), no duplicada en M2 ni en M3: ambos producen el modelo canónico y el servicio lo firma.
3. **M7 y M8 no conocen el canal de autenticación**: la UI de administración muestra el canal como dato del catálogo, y el microfront no distingue Entra de WSO2 más allá de "redirección" vs. "captura de credenciales" (RF-008).
4. **El microfront de login (M8) es lógica de presentación pura**: no valida tokens ni consulta el catálogo; delega en M1/M4.

## 3. Módulo 0 — Fundación

Bloque base **obligatorio antes** de cualquier lógica de negocio. Define el tipo global del contrato, las validaciones compartidas y las conexiones centrales.

### 3.1 Tipado global y contratos

| Elemento | Definición | Tipo |
|---|---|---|
| `RequestContext` | `record RequestContext(String applicationId, String correlationId, Instant receivedAt, String clientIp)` | Propagado por toda la cadena; único punto de correlación (RF-005). |
| `AuthenticationChannel` | `enum { ENTRA_ID, WSO2 }` | Canal único por aplicación (RN-DR-002). |
| `RoutingRule` | `record RoutingRule(String applicationId, AuthenticationChannel channel, List<String> redirectUris, Set<String> allowedAudiences, Duration tokenTtl, boolean active)` | Regla de enrutamiento (§12.1 de architecture). |
| `CanonicalClaims` | `record CanonicalClaims(String subject, String displayName, String email, String upn, Set<String> roles, Set<String> amr, AuthenticationChannel channel, String applicationId)` | Claims normalizados (RF-004). |
| `IssuedToken` | `record IssuedToken(String token, Instant expiresAt, String jti)` | Token emitido y su metadato. |
| `TokenIntrospection` | `record TokenIntrospection(boolean active, CanonicalClaims claims, Instant expiresAt, String errorCode)` | Resultado de verificación (RF-003). |
| `AuditEvent` | `record AuditEvent(String correlationId, String applicationId, AuthenticationChannel channel, AuditOutcome outcome, String failureReason, String subjectRef, String clientIp, Long durationMs, Map<String,Object> metadata)` | Evento de auditoría (RF-005). |
| `AuditOutcome` | `enum { SUCCESS, INVALID_CREDENTIALS, APP_NOT_REGISTERED, APP_INACTIVE, TOKEN_INVALID, PROVIDER_UNAVAILABLE, ACCESS_DENIED }` | Catálogo cerrado de desenlaces auditables. |
| `ApiError` / `ErrorCode` | `enum` de códigos estables de §15.5 de architecture | Sobre de error uniforme. |

### 3.2 Validaciones compartidas

| Validador | Regla | Aplicado en |
|---|---|---|
| `ApplicationIdValidator` | `^[a-z0-9][a-z0-9-]{2,63}$`; no vacío; case-insensitive → normalizado a minúsculas | M1 (entrada), M6 (persistencia) |
| `RedirectUriValidator` | URI absoluta, esquema `https` (o `http` solo en DEV), host en la allowlist del ambiente, sin fragmento ni wildcard | M1, M6, M7 |
| `AudienceValidator` | No vacío; cada audiencia con formato `urn:` o URI | M4, M6 |
| `TokenTtlValidator` | 60 s ≤ TTL ≤ 3600 s `[derivado]` | M6 |
| `SecretRefValidator` | Formato de referencia al secreto de OpenShift; nunca contiene el valor | M6 |
| `ClientIdValidator` | No vacío, longitud ≤ 128, sin espacios | M6 |

Todas las validaciones son **compartidas** (una implementación, usada por M1, M6 y M7 mediante el contrato de API), no duplicadas por módulo.

### 3.3 Conexiones centrales

| Conexión | Tecnología | Configuración | Requisito |
|---|---|---|---|
| Base de Datos Interna | PostgreSQL 16 `[derivado]` vía Spring Data JPA + Flyway | `monex.registry.datasource.*` (URL, usuario, `secretRef` de la contraseña) | OQ-003, DEC-005 |
| Secretos | OpenShift Secrets montados como archivos/secretos de entorno | `monex.secrets.*` | RNF-001, DEC-004 |
| Microsoft Entra ID | Issuer, JWKS, endpoints Authorization/Token | `monex.entra.*` (tenant, client_id, `secretRef`) | RF-006 |
| WSO2 (Axtel) | Endpoints SAML/OIDC, `serviceUser` de Axtel | `monex.wso2.*` (host, `secretRef`, timeouts) | RF-007, RNF-002 |
| Clave de firma de tokens | Par RSA en OpenShift Secrets; JWKS propio publicado | `monex.token.signing.*` | RF-004 |
| Auditoría | Mismo esquema, escritura en `REQUIRES_NEW` + cola de reintento | `monex.audit.*` | RF-005, CB-11 |

### 3.4 Reglas de M0

1. **Arranque fail-fast**: si falta un secreto obligatorio, el proceso no arranca con valores por defecto inseguros.
2. **Parametrización por ambiente** (`dev`, `qa`, `prod`) con perfil explícito; DEV apunta a instancias de prueba de Entra ID y WSO2 Dev, UAT/QA a secretos y URIs de homologación, PROD a ARO con réplicas múltiples y secretos en OpenShift Secrets / CyberArk (§3.2 del documento).
3. **Sin dependencias de dominio**: M0 no importa `routing/`, `token/model` ni `entra/`/`wso2/`.
4. **Contrato de correlación** obligatorio en todas las capas: M0 provee `RequestContextFilter` que genera/valida `X-Correlation-Id`.

### 3.5 Piezas de M0 implementadas en la plantilla base (F0, US-001)

> Implementado y verificado en el change `CHG-20261211-001` (F0 — Fundación). La lista fija qué quedó en la base y qué no.

| Pieza | Ubicación | Nota |
|---|---|---|
| `AuthenticationChannel` | `common/dto` | Tipado global; el canal lo comparten routing, adaptadores y modelo canónico sin dependencias inversas entre `routing` y `token/model`. |
| `PlaceholderSecretResolver` | `common/security` | Resuelve secretos por nombre de Secret contra `monex.secrets.mount-root`, por ruta absoluta montada (POSIX y Windows) o por variable `MONEX_SECRET_<NOMBRE>`; `require()` lanza `MissingSecretException` con nombre lógico y referencia. Nunca lee properties planas. |
| `EnvironmentProfileValidator` | `config` | Arranque fail-fast si `SPRING_PROFILES_ACTIVE` falta o no es `dev|qa|prod`, y si un secreto de `monex.secrets.required` no resuelve. |
| Validadores compartidos | `common/validation` | Una sola implementación por regla: `ApplicationIdValidator`, `RedirectUriValidator` (allowlist por ambiente; `http` solo en DEV), `AudienceValidator`, `TokenTtlValidator` (60–3600 s), `SecretRefValidator`, `ClientIdValidator`. |
| Propiedades tipadas | `config` | JSR-380 para `monex.entra`, `monex.wso2`, `monex.registry`, `monex.token.signing`, `monex.audit`, `monex.secrets` y `monex.security` (JWKS del resource server parametrizado por ambiente). |
| Quality gate | build | Spotless (formato Eclipse, línea 120) + Checkstyle (métodos ≤ 50 líneas, complejidad ciclomática ≤ 10, sin imports comodín ni sin usar, sin campos mutables públicos) en `validate`; JaCoCo con umbral 80 % de líneas / 70 % de ramas en `verify`; OWASP dependency-check activable con `-Psecurity-scan` (falla con CVSS ≥ 7, supresiones documentadas y fechadas). |
| Pruebas sin red | tests | Test de arquitectura de frontera de paquetes, validación estructural de los manifiestos de ARO, prueba anti-secretos sobre archivos de configuración y placeholders trazables por RF-001..RF-008 (etiquetados `placeholder`, excluidos de Failsafe). |
| Esquema base | `database/` | Esquemas `registry` y `audit`: `registry_application` con checks de canal/estado/TTL, historial versionado JSONB y `audit_event` indexado por tiempo, aplicación y desenlace. Motor definitivo pendiente en OQ-003. |

**Decisiones locales de F0** `[derivado]`, integradas en este spec desde el change `CHG-20261211-001`:

1. El motor PostgreSQL 16 de `specs/architecture` §10 se trata como derivado (OQ-003 abierto): el esquema entregado no fija el modelo definitivo.
2. La auditoría en Fase 1 vive en el esquema `audit` de la misma base interna; el destino definitivo sigue en OQ-006 (retención 365 días como default configurable).
3. La fila de ejemplo del catálogo (`V2__seed_reference_application.sql`) es de DEV, idempotente y solo con `credential_secret_ref`.
4. Los manifiestos de `deploy/` no se ejecutan desde el repositorio (DEC-009); la Route sin `host` y la NetworkPolicy con deny por defecto son la convención.
5. Los perfiles `qa`/`prod` no exponen URIs con credencial; en PROD varios valores llegan por ConfigMap/env de ARO con defaults fijados en el YAML.

## 4. Contratos de integración (firmas, tipos de entrada/salida)

### 4.1 Interfaz interna del proveedor de identidad (M1 ↔ M2/M3)

La abstracción que materializa RF-008 dentro del backend:

```java
public interface IdentityProvider {

    /** Canal que este proveedor implementa. */
    AuthenticationChannel channel();

    /** Inicia el flujo: para Entra ID devuelve la URL de redirección a las pantallas nativas; para WSO2, null. */
    AuthenticationChallenge initiate(AuthenticationRequest request, RequestContext context);

    /** Consume la respuesta del IdP (code, assertion SAML o resultado de callback) y devuelve los claims canónicos. */
    CanonicalClaims complete(AuthenticationCallback callback, RequestContext context);

    /** Autenticación directa con credenciales (flujo WSO2 / microfront). */
    CanonicalClaims authenticate(Credentials credentials, RequestContext context);
}
```

| Tipo | Campos | Notas |
|---|---|---|
| `AuthenticationRequest` | `applicationId`, `redirectUri`, `scopes`, `state`, `nonce`, `loginHint` | `state`/`nonce` son obligatorios en el flujo Entra (PKCE). |
| `AuthenticationChallenge` | `kind` (`REDIRECT` \| `FORM` \| `NONE`), `redirectUrl`, `formAction`, `fields`, `expiresAt` | `REDIRECT` → Entra ID; `FORM` → WSO2. |
| `AuthenticationCallback` | `code`, `state`, `idToken`, `samlResponse`, `error`, `errorDescription` | Transporta la respuesta cruda del IdP. |
| `Credentials` | `username`, `password` | Solo para el flujo WSO2; nunca se persiste ni se loguea. |
| `IdentityProviderException` | `providerErrorCode`, `retryable`, `httpStatus` | Base de los errores de M2/M3 (CB-07, CB-08). |

### 4.2 Contrato de tokens (M4)

```java
public interface TokenService {
    IssuedToken issue(CanonicalClaims claims, String applicationId, RoutingRule rule);
    TokenIntrospection verify(String token, String applicationId);
    CanonicalClaims normalize(IdTokenClaims raw, AuthenticationChannel channel);
}
```

### 4.3 Contrato de auditoría (M5)

```java
public interface AuditRecorder {
    void record(AuditEvent event);                 // escritura con cola de reintento (CB-11)
    List<AuditEvent> query(AuditQuery query);       // consulta para auth-admin-ui (RF-005)
}
```

### 4.4 Contrato del catálogo (M6)

```java
public interface ApplicationRegistry {
    Optional<ApplicationView> findByApplicationId(String applicationId);
    ApplicationView save(ApplicationCommand command, RequestContext context);
    ApplicationView updateStatus(String applicationId, ApplicationStatus status, RequestContext context);
    List<ApplicationHistoryView> history(String applicationId);
}
```

`ApplicationView` **nunca** expone el valor de un secreto: solo `credentialSecretRef`, `channel`, `redirectUris`, `allowedAudiences`, `tokenTtl`, `status`, `version`.

### 4.5 Contrato HTTP de `auth-consumer` (M8)

Contrato público y estable; ver §15.6 de `specs/architecture` para el detalle. Puntos clave:

- `login(options)` → `AuthSession { accessToken, expiresAt, applicationId, authChannel, correlationId }`.
- `logout(applicationId)` → revocación del `jti` (evento de auditoría).
- `introspect(token, applicationId)` → `TokenIntrospection`.
- `revalidateSession()` → **pendiente de OQ-007** (dentro o fuera del alcance de "administración avanzada de sesiones" excluida).

### 4.6 Reglas de los contratos

1. Los contratos se declaran **en el consumidor** (M1 define `IdentityProvider`; M0/M4/M5/M6 definen sus interfaces) y se implementan en el proveedor: evita dependencias inversas y permite sustituir un adaptador sin tocar a los demás.
2. Ningún contrato expone secretos, tokens crudos del IdP ni claims específicos de un proveedor fuera de su módulo.
3. Los contratos de M8 son los únicos que las apps cliente consumen: **es la frontera de la abstracción** (RF-008).
4. Todo método de contrato que cruce proceso o red es idempotente por `correlation_id` cuando aplica (reintentos no duplican eventos de auditoría).

## 5. Detalle por módulo

### M0 — Fundación

- **Responsabilidad**: configuración multi-ambiente, cadena de seguridad de plataforma, contratos y DTOs comunes, validadores compartidos, conexión a la base interna, resolución de secretos y propagación de correlación.
- **Entradas**: variables de entorno / perfil de ambiente; OpenShift Secrets; peticiones HTTP entrantes.
- **Salidas**: `RequestContext` normalizado, beans de configuración tipados, `ErrorCode` homogenous, beans de acceso a datos.
- **Cubre**: RNF-001, RNF-005, RNF-006 (base), CB-01, CB-09, CB-11 (infraestructura de la cola).
- **Depende de**: nada (es la base).
- **Notas**: §3.3 de `specs/architecture`; el fallo de arranque por secreto ausente es un requisito de seguridad, no una convención.

### M1 — `auth` (Gestor / fachada)

- **Responsabilidad**: única superficie de autenticación; resolver el canal por `application_id`; validar `redirect_uri`; invocar el proveedor; delegar la emisión del token; registrar el evento; exponer las APIs internas estandarizadas.
- **Entradas**: `POST /api/v1/auth/{application_id}/login`, `GET /api/v1/auth/{application_id}/callback`, `POST /api/v1/auth/{application_id}/token`, `POST /api/v1/auth/introspect`, `POST /api/v1/auth/{application_id}/logout`; credenciales (solo flujo WSO2); `client_secret`/PKCS12 de la app cliente.
- **Salidas**: token normalizado (JWT), redirecciones 302 a Entra ID, sobre de error uniforme, eventos de auditoría.
- **Cubre**: RF-001, RF-002, RF-006, RF-007, RF-008; CB-01, CB-02, CB-05, CB-06, CB-07, CB-08, CB-10, CB-13.
- **Depende de**: M0, M6 (catálogo), M2, M3 (vía `IdentityProvider`), M4, M5.
- **Notas**: el enrutamiento es **determinista** por catálogo; no hay heurísticas ni failover entre proveedores. `ApplicationNotFound` y `ApplicationInactive` devuelven el mismo mensaje al cliente para no revelar la existencia del catálogo.

### M2 — `entra-id-auth` (Identidad interna)

- **Responsabilidad**: flujo OIDC nativo contra Microsoft Entra ID: generación de `state`/`nonce` con PKCE, redirección a las pantallas nativas de Microsoft, intercambio de `code`, verificación del `id_token` contra el JWKS del tenant, y mapeo de claims al modelo canónico. MFA **nunca** se implementa aquí: es el de Microsoft.
- **Entradas**: `AuthenticationRequest` con `redirectUri` autorizado; callback con `code` y `state`.
- **Salidas**: `AuthenticationChallenge(kind=REDIRECT)`; `CanonicalClaims` con `amr` que refleja el MFA nativo; `IdentityProviderException` no reintentable en errores de credenciales.
- **Cubre**: RF-002, RF-006; CB-04, CB-08.
- **Depende de**: M0, M4 (normalización), M2 usa el `TokenService` solo para normalizar.
- **Notas**: el `state`/`nonce` se persisten con TTL breve para validar el callback (reutilización de estado → rechazo). No se crean pantallas propias de login ni de MFA (§4.7).

### M3 — `wso2-auth` (Identidad externa)

- **Responsabilidad**: autenticación contra WSO2 on-premise por enlace privado Axtel: SAML 2.0 (SP con keystore PKCS12 por aplicación), Client Credentials, PKCS12 y OIDC; validación de la assertion (firma, `Destination`, `Audience`, condición temporal, `InResponseTo`) y de los tokens de WSO2.
- **Entradas**: `Credentials` (del microfront) o `AuthenticationCallback` con `samlResponse`; credencial del cliente desde OpenShift Secrets.
- **Salidas**: `AuthenticationChallenge(kind=FORM)` cuando aplica; `CanonicalClaims`; `IdentityProviderException` con `retryable=true` para timeouts de Axtel.
- **Cubre**: RF-002, RF-007; CB-03, CB-07, CB-10.
- **Depende de**: M0, M4.
- **Notas**: todo el tráfico sale del clúster ARO por Axtel; WSO2 no se expone a internet (RNF-002). Timeout, reintento acotado y circuit breaker por destino. **No** se reconfigura WSO2 (§4.7).

### M4 — `token-service`

- **Responsabilidad**: normalizar claims de Entra ID y WSO2 al modelo canónico; **emitir** el JWT firmado para la `application_id` (audience, TTL, `jti`, `kid`); **verificar** criptográficamente firma, vigencia, `iss`, `aud` y claims; mantener la clave de firma y su rotación.
- **Entradas**: `CanonicalClaims` + `RoutingRule` (emisión); token recibido + `application_id` (verificación).
- **Salidas**: `IssuedToken`; `TokenIntrospection`; `TokenValidationException` con código estable.
- **Cubre**: RF-003, RF-004; CB-05, CB-10.
- **Depende de**: M0, M6 (reglas de audiencia/TTL del catálogo).
- **Notas**: algoritmo de firma **fijado por configuración** (nunca por el header del token); clave privada en OpenShift Secrets; publicación de JWKS propio para verificación por los clientes.

### M5 — `audit`

- **Responsabilidad**: construir, sanitizar y persistir centralmente los eventos de autenticación; garantizar la entrega (cola local + reintento); exponer la consulta para `auth-admin-ui`.
- **Entradas**: `AuditEvent` desde M1, M2, M3, M4, M7.
- **Salidas**: filas en `audit_event`; `AuditEvent` en la consulta; métrica `audit_backlog_size`.
- **Cubre**: RF-005; CB-01, CB-02, CB-05, CB-11, CB-12.
- **Depende de**: M0.
- **Notas**: escritura en `REQUIRES_NEW` para no revertir la transacción de negocio; sanitización obligatoria (sin contraseñas, tokens ni secretos); destino y retención por confirmar (OQ-006, SUG-003).

### M6 — `app-registry` (Base de Datos Interna de Aplicaciones)

- **Responsabilidad**: única fuente de verdad de la matriz de aplicaciones autorizadas; CRUD del catálogo con validación; versionado del histórico; **referencias** a los secretos de OpenShift (nunca los valores).
- **Entradas**: `ApplicationCommand` desde `auth-admin-ui` (autorizado); `applicationId` en cada autenticación.
- **Salidas**: `ApplicationView` (sin valores de secreto); `RoutingRule` para M1; historial versionado.
- **Cubre**: RF-001, RF-005, RF-008; RNF-001; CB-01, CB-02, CB-06, CB-10.
- **Depende de**: M0.
- **Notas**: `application_id` es la clave de enrutamiento; el canal es único e inmutable por versión del registro (cambiar de canal exige nueva versión y auditoría del cambio). Motor de base pendiente (OQ-003).

### M7 — `auth-admin-ui`

- **Responsabilidad**: interfaz de administración del catálogo: alta, edición, activación/desactivación y consulta de aplicaciones, y vista del registro de auditoría.
- **Entradas**: sesión del operador autenticado con Entra ID (roles/claims); llamadas a las APIs de administración de M1/M6 y a la consulta de auditoría de M5.
- **Salidas**: peticiones REST autenticadas; acciones de administración auditadas.
- **Cubre**: RF-005, RF-008; RN-DR-012; CB-12.
- **Depende de**: M0 (contratos), M6, M5 (vía API de M1); **no** accede a la base de datos directamente.
- **Notas**: acceso restringido por roles/claims de Entra ID; nunca muestra ni permite escribir el valor de un secreto (solo la referencia); tokens de design system de `specs/product` §4; no administra usuarios, grupos, roles corporativos, MFA ni directorios (§4.7).

### M8 — `auth-consumer` (librería + microfront)

- **Responsabilidad**: ofrecer a las apps cliente **una** interfaz y librería unificadas de autenticación, ocultando Entra ID/WSO2 y sus protocolos; para Entra ID gestionar la redirección transparente y recibir el token; para WSO2 ofrecer el microfront de login desacoplado desplegable en el namespace del cliente o el consumo directo por APIs REST.
- **Entradas**: opciones de login de la app cliente (`applicationId`, `redirectUri`, `scopes`); credenciales solo en el microfront WSO2; token almacenado en el navegador.
- **Salidas**: `AuthSession` con `accessToken`, `expiresAt`, `applicationId`, `authChannel`, `correlationId`; redirección a Entra ID; error de login unificado.
- **Cubre**: RF-008, RF-001; CB-03, CB-09.
- **Depende de**: M1/M4 vía HTTP interno; **no** depende de Entra ID ni de WSO2 directamente.
- **Notas**: el microfront se despliega **dentro del namespace de cada aplicativo cliente** (banca, fx, trader, fx-admin) y se comunica internamente con `auth` — evita exponer el namespace central a internet (RN-DR-010). No implementa MFA propio ni portales de usuario final. `revalidateSession()` pendiente de OQ-007.

## 6. Estrategia de implementación secuencial

Orden por fases; **cada módulo depende solo de los anteriores**.

| Fase | Etapa | Módulos | Prerrequisitos | Hito verificable |
|---|---|---|---|---|
| **F0** | Fundación | **M0** | — | Arranque fail-fast con secretos de OpenShift, contexto de correlación, validadores compartidos, esquema y migraciones Flyway aplicados, health check operativo. |
| **F1** | Núcleo de identidad | **M4**, **M6** | M0 | Emisión/verificación de JWT con pruebas de firma/vigencia/audience; catálogo CRUD con versionado e historial; reglas de enrutamiento puras probadas. |
| **F2** | Fachada y enrutamiento | **M1** | M0, M4, M6 | `POST /api/v1/auth/{application_id}/login` resolviendo canal por `application_id`; errores CB-01/CB-02/CB-06 verificados; latencia propia < 150 ms medida. |
| **F3** | Proveedores | **M2**, **M3** | M1, M4 | Flujo interno completo con redirección a Entra ID y MFA nativo; flujo externo completo contra WSO2 (simulado en QA, real en integración por Axtel); auditoría de ambos. |
| **F4** | Auditoría | **M5** | M0 | Eventos persistidos con sanitización, cola de reintento (CB-11), consulta por aplicación/canal/resultado. |
| **F5** | Administración | **M7** | M1, M6, M5 | Alta/edición de aplicaciones protegida por roles/claims de Entra ID; historial visible; auditoría de cada cambio. |
| **F6** | Consumo e integración | **M8** | M1, M4 | Microfront de login desplegado en un namespace piloto; SDK publicado; integraciones piloto en `banca`, `fx`, `trader`, `fx-admin` (§3.1 etapa 3). |
| **F7** | Calidad y salida | — (todos) | F0..F6 | Pruebas E2E internas y externas, pruebas de estrés y rendimiento, escaneo de vulnerabilidades y remediación, hypercare (§3.1 etapa 4, §4.2). |

### 6.1 Correspondencia con las etapas del documento

| Etapa del documento (§3.1) | Fases de este plan | Responsable |
|---|---|---|
| Habilitación de Infraestructura, Red y Seguridad en ARO | Precede F0 (actividad de Monex — §4.7) | Monex |
| Construcción del Núcleo Centralizador y Módulo Admin (`auth`, `entra-id-auth`, `wso2-auth`) | F0, F1, F2, F3, F5 | Qualtop |
| Desarrollo e Integración del Componente Consumidor (`auth-consumer`) | F6 | Qualtop |
| Pruebas de Calidad, Validación de Sesiones y Salida a Producción | F7 (+ validación de revalidación sujeta a OQ-007) | Qualtop |

### 6.2 Reglas de la secuencia

1. **M0 precede a todo**: no se escribe lógica de enrutamiento, tokens ni UI antes de que existan contratos, validadores y configuración por ambiente.
2. **M4 y M6 preceden a M1**: sin token normalizado ni catálogo no hay regla de enrutamiento; por eso se implementan antes que la fachada.
3. **M1 precede a M2/M3**: la fachada define `IdentityProvider`; los adaptadores se integran después contra un contrato estable.
4. **M5 se integra de forma transversal** pero su persistencia se cierra en F4 para no bloquear el arranque de F0..F3 con el destino de auditoría aún abierto (OQ-006).
5. **M7 y M8 son los últimos** porque dependen de contratos estables de catálogo, token y auditoría.
6. **Ninguna fase puede iniciar sin cerrar sus OQ**: F0 requiere OQ-002 y OQ-003; F5 y F4 requieren OQ-006; F6 requiere OQ-004; F7 requiere OQ-007.
