# Resolución de secretos (RNF-001, DEC-004)

## Regla

El repositorio **no contiene valores de secretos**: ni contraseñas, ni claves privadas, ni URIs con
credencial embebida. La configuración solo lleva **referencias** (`*-secret-ref` con el nombre del
Secret de OpenShift, o `*-file` con la ruta montada). Lo verifican automáticamente
`NoSecretsInRepositoryTest` y `DeployManifestsTest`.

## Mecanismo (`PlaceholderSecretResolver`)

1. Si la referencia es una ruta absoluta (POSIX o Windows), se lee el archivo montado.
2. Si no, se resuelve por nombre contra `monex.secrets.mount-root`
   (default `/etc/monex/secrets`).
3. Si no existe el archivo, se intenta la variable de entorno `MONEX_SECRET_<NOMBRE>`.
4. Si nada resuelve, `require()` lanza `MissingSecretException` con el nombre lógico y la referencia.

`EnvironmentProfileValidator` ejecuta `require()` sobre `monex.secrets.required` en el arranque: si
falta un secreto obligatorio, el proceso aborta con mensaje explícito (fail-fast). Nunca hay un valor
por defecto inseguro.

## Convención de nombres

| Secreto | Referencia DEV | Referencia QA | Referencia PROD |
|---|---|---|---|
| Clave privada de firma de tokens | `token-signing-key-dev` | `token-signing-key-qa` | `token-signing-key-prod` |
| Contraseña de la base interna | `registry-password-dev` | `registry-password-qa` | `registry-password-prod` |
| Client secret de Entra ID | `entra-client-secret-dev` | `entra-client-secret-qa` | `entra-client-secret-prod` |
| Usuario de servicio de WSO2 | `wso2-service-user-dev` | `wso2-service-user-qa` | `wso2-service-user-prod` |

Los Secret reales los crea y rota Monex en cada ambiente (ver plantilla de referencias en
`deploy/secret-refs.example.yaml`). La integración directa con CyberArk queda relegada (DEC-004).

## Prohibido

- Versionar `*.pkcs12`, `*.pem`, `*.key`, `*.jks`, `.env` con valores (lo excluye `.gitignore`).
- Registrar tokens o secretos en logs (los logs usan solo el correlation id).
- Introducir valores de secreto por properties planas: el resolver no las lee.
