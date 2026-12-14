package com.monex.auth.routing;

/**
 * Error de un proveedor de identidad (specs/modules 4.1).
 *
 * <p>
 * Base de los errores de M2 y M3: distingue entre fallos reintentables (timeouts del enlace privado) y fallos no
 * reintentables (credenciales invalidas).
 */
public class IdentityProviderException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String providerErrorCode;
    private final boolean retryable;
    private final int httpStatus;

    public IdentityProviderException(String providerErrorCode, boolean retryable, int httpStatus, String message) {
        super(message);
        this.providerErrorCode = providerErrorCode;
        this.retryable = retryable;
        this.httpStatus = httpStatus;
    }

    public String getProviderErrorCode() {
        return providerErrorCode;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
