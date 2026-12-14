package com.monex.auth.common.error;

/**
 * Catalogo cerrado de codigos de error estables (specs/architecture 15.5).
 *
 * <p>
 * Los codigos son parte del contrato publico: no se renombran ni se reutilizan con otro significado.
 */
public enum ErrorCode {

    APPLICATION_ID_REQUIRED,
    APPLICATION_NOT_REGISTERED,
    APPLICATION_INACTIVE,
    INVALID_REDIRECT_URI,
    INVALID_CREDENTIALS,
    TOKEN_INVALID,
    TOKEN_EXPIRED,
    CLIENT_AUTH_FAILED,
    PROVIDER_UNAVAILABLE,
    ACCESS_DENIED,
    VALIDATION_ERROR,
    INTERNAL_ERROR
}
