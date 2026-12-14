-- Migracion base del modulo Authenticator (specs/architecture 10.1 - 10.3).
-- El esquema lo crea Flyway, nunca Hibernate (specs/architecture 10.4).
-- No se almacenan valores de secretos: solo la referencia al Secret de OpenShift (RNF-001).
-- Motor: PostgreSQL 16 [derivado] (OQ-003 abierto).

CREATE SCHEMA IF NOT EXISTS registry;
CREATE SCHEMA IF NOT EXISTS audit;

-- 10.1 Catalogo de aplicaciones autorizadas
CREATE TABLE IF NOT EXISTS registry.registry_application (
    id                     BIGSERIAL PRIMARY KEY,
    application_id         VARCHAR(64)  NOT NULL,
    display_name           VARCHAR(128) NOT NULL,
    authentication_channel VARCHAR(16)  NOT NULL,
    status                 VARCHAR(16)  NOT NULL,
    client_id              VARCHAR(128) NOT NULL,
    credential_secret_ref  VARCHAR(256) NOT NULL,
    redirect_uris          TEXT[]        NOT NULL,
    allowed_audiences      TEXT[]        NOT NULL,
    token_ttl_seconds      INTEGER       NOT NULL DEFAULT 900,
    created_at             TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_by             VARCHAR(128)  NOT NULL,
    updated_by             VARCHAR(128)  NOT NULL,
    version                INTEGER       NOT NULL DEFAULT 1,
    CONSTRAINT uq_registry_application_application_id UNIQUE (application_id),
    CONSTRAINT ck_registry_application_channel CHECK (authentication_channel IN ('ENTRA_ID', 'WSO2')),
    CONSTRAINT ck_registry_application_status   CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_registry_application_ttl      CHECK (token_ttl_seconds BETWEEN 60 AND 3600),
    CONSTRAINT ck_registry_application_redirects CHECK (cardinality(redirect_uris) > 0),
    CONSTRAINT ck_registry_application_audiences CHECK (cardinality(allowed_audiences) > 0)
);

CREATE INDEX IF NOT EXISTS ix_registry_application_channel_status
    ON registry.registry_application (authentication_channel, status);

-- 10.2 Versionado del catalogo [derivado]
CREATE TABLE IF NOT EXISTS registry.registry_application_history (
    id             BIGSERIAL PRIMARY KEY,
    application_id VARCHAR(64) NOT NULL,
    snapshot       JSONB       NOT NULL,
    changed_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    changed_by     VARCHAR(128) NOT NULL,
    CONSTRAINT fk_registry_history_application
        FOREIGN KEY (application_id) REFERENCES registry.registry_application (application_id)
);

CREATE INDEX IF NOT EXISTS ix_registry_application_history
    ON registry.registry_application_history (application_id, changed_at DESC);

-- 10.3 Registro centralizado de eventos (RF-005)
CREATE TABLE IF NOT EXISTS audit.audit_event (
    id             BIGSERIAL PRIMARY KEY,
    occurred_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    correlation_id UUID        NOT NULL,
    application_id VARCHAR(64),
    channel        VARCHAR(16),
    outcome        VARCHAR(32) NOT NULL,
    failure_reason VARCHAR(256),
    subject_ref    VARCHAR(128),
    client_ip      INET,
    duration_ms    INTEGER,
    metadata       JSONB,
    CONSTRAINT ck_audit_event_outcome CHECK (outcome IN (
        'SUCCESS', 'INVALID_CREDENTIALS', 'APP_NOT_REGISTERED', 'APP_INACTIVE',
        'TOKEN_INVALID', 'PROVIDER_UNAVAILABLE', 'ACCESS_DENIED'))
);

CREATE INDEX IF NOT EXISTS ix_audit_event_occurred_at
    ON audit.audit_event (occurred_at DESC);

CREATE INDEX IF NOT EXISTS ix_audit_event_application
    ON audit.audit_event (application_id, occurred_at DESC);

CREATE INDEX IF NOT EXISTS ix_audit_event_outcome
    ON audit.audit_event (outcome, occurred_at DESC);
