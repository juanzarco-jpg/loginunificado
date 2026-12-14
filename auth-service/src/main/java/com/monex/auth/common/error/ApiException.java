package com.monex.auth.common.error;

/**
 * Excepcion de dominio con codigo de error estable y estado HTTP asociado.
 *
 * <p>
 * Los controladores nunca construyen la respuesta de error: la mapea {@link GlobalExceptionHandler} (specs/architecture
 * 7).
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode errorCode;
    private final int httpStatus;

    public ApiException(ErrorCode errorCode, int httpStatus, String message) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public ApiException(ErrorCode errorCode, int httpStatus, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
