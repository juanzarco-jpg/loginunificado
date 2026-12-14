package com.monex.auth.audit;

/**
 * Catalogo cerrado de desenlaces auditables (specs/modules 3.1).
 */
public enum AuditOutcome {

    SUCCESS,
    INVALID_CREDENTIALS,
    APP_NOT_REGISTERED,
    APP_INACTIVE,
    TOKEN_INVALID,
    PROVIDER_UNAVAILABLE,
    ACCESS_DENIED
}
