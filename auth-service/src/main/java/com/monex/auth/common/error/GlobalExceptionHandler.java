package com.monex.auth.common.error;

import com.monex.auth.common.context.RequestContextProvider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Mapeo central de excepciones a respuestas HTTP (specs/architecture 15.5).
 *
 * <p>
 * Ningun controlador construye respuestas de error: todas pasan por aqui, de modo que el sobre y el codigo de error
 * sean uniformes.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final RequestContextProvider requestContextProvider;

    public GlobalExceptionHandler(RequestContextProvider requestContextProvider) {
        this.requestContextProvider = requestContextProvider;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiErrorResponse> handleApiException(ApiException exception) {
        String correlationId = correlationId();
        log.warn("api_error code={} corr={} status={}", exception.getErrorCode(), correlationId,
                exception.getHttpStatus());
        return ResponseEntity.status(exception.getHttpStatus())
                .body(ApiErrorResponse.of(exception.getErrorCode(), exception.getMessage(), correlationId));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        String correlationId = correlationId();
        log.warn("validation_error corr={}", correlationId);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiErrorResponse.of(ErrorCode.VALIDATION_ERROR,
                "La solicitud no cumple el contrato de la API.", correlationId));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Void> handleNoResourceFound(NoResourceFoundException exception) {
        // Ruta inexistente (p. ej. documentacion OpenAPI deshabilitada en qa/prod, US-002): 404 real
        // y sin sobre de error, nunca el 500 del catch-all (AC-02).
        log.debug("no_resource corr={}", correlationId());
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception exception) {
        String correlationId = correlationId();
        log.error("unexpected_error corr={}", correlationId, exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiErrorResponse.of(ErrorCode.INTERNAL_ERROR, "Error interno.", correlationId));
    }

    private String correlationId() {
        return requestContextProvider.current().map(context -> context.correlationId()).orElse("unknown");
    }

    /**
     * Codigo HTTP por defecto segun el catalogo de errores.
     *
     * @param errorCode
     *            codigo de error
     * @return estado HTTP asociado
     */
    public static HttpStatus defaultStatus(ErrorCode errorCode) {
        return switch (errorCode) {
            case APPLICATION_ID_REQUIRED, INVALID_REDIRECT_URI, VALIDATION_ERROR -> HttpStatus.BAD_REQUEST;
            case APPLICATION_NOT_REGISTERED, INVALID_CREDENTIALS, TOKEN_INVALID, TOKEN_EXPIRED, CLIENT_AUTH_FAILED ->
                HttpStatus.UNAUTHORIZED;
            case APPLICATION_INACTIVE, ACCESS_DENIED -> HttpStatus.FORBIDDEN;
            case PROVIDER_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case INTERNAL_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
