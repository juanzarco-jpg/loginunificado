-- Fila de ejemplo del catalogo para el ambiente DEV (specs/architecture 10.1).
-- Solo contiene la REFERENCIA al secreto de OpenShift, nunca su valor (RNF-001).

INSERT INTO registry.registry_application (
    application_id,
    display_name,
    authentication_channel,
    status,
    client_id,
    credential_secret_ref,
    redirect_uris,
    allowed_audiences,
    token_ttl_seconds,
    created_at,
    updated_at,
    created_by,
    updated_by,
    version
)
VALUES (
    'banca-personas',
    'Banca Personas (DEV)',
    'WSO2',
    'ACTIVE',
    'banca-personas-dev',
    'banca-personas-credential-dev',
    ARRAY['https://banca-dev.monex.internal/auth/callback'],
    ARRAY['urn:monex:banca-personas'],
    900,
    now(),
    now(),
    'system:flyway',
    'system:flyway',
    1
)
ON CONFLICT (application_id) DO NOTHING;
