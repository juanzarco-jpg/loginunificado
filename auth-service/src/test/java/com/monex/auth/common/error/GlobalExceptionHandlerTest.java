package com.monex.auth.common.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.monex.auth.common.context.RequestContextProvider;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;

/**
 * Pruebas del mapeo central de excepciones (specs/architecture 15.5).
 *
 * <p>
 * Verifica el sobre de error uniforme: codigo estable, mensaje sin datos internos y correlation id del contexto (o
 * {@code unknown} si no hay contexto).
 */
class GlobalExceptionHandlerTest {

    private final RequestContextProvider provider = mock(RequestContextProvider.class);
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler(provider);

    @Test
    @DisplayName("Mapea una ApiException al estado y codigo declarados")
    void mapsApiExceptionToDeclaredStatus() {
        ApiException exception = new ApiException(ErrorCode.APPLICATION_NOT_REGISTERED, HttpStatus.UNAUTHORIZED.value(),
                "La solicitud no pudo autenticarse.");

        ResponseEntity<ApiErrorResponse> response = handler.handleApiException(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().error()).isEqualTo(ErrorCode.APPLICATION_NOT_REGISTERED);
        assertThat(response.getBody().correlationId()).isEqualTo("unknown");
    }

    @Test
    @DisplayName("Propaga el correlation id del contexto cuando existe")
    void propagatesCorrelationIdFromContext() {
        when(provider.current()).thenReturn(Optional.of(new com.monex.auth.common.context.RequestContext(
                "banca-personas", "corr-42", java.time.Instant.now(), null)));
        ApiException exception = new ApiException(ErrorCode.PROVIDER_UNAVAILABLE,
                HttpStatus.SERVICE_UNAVAILABLE.value(), "El proveedor de identidad no esta disponible.");

        ResponseEntity<ApiErrorResponse> response = handler.handleApiException(exception);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().correlationId()).isEqualTo("corr-42");
    }

    @Test
    @DisplayName("Mapea un error de validacion a 400 con codigo VALIDATION_ERROR")
    void mapsValidationErrorsToBadRequest() {
        MethodArgumentNotValidException exception = org.mockito.Mockito.mock(MethodArgumentNotValidException.class);

        ResponseEntity<ApiErrorResponse> response = handler.handleValidation(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().error()).isEqualTo(ErrorCode.VALIDATION_ERROR);
    }

    @Test
    @DisplayName("Mapea cualquier error inesperado a 500 sin exponer el mensaje")
    void hidesUnexpectedErrorDetails() {
        ResponseEntity<ApiErrorResponse> response = handler
                .handleUnexpected(new IllegalStateException("secreto-interno"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().errorDescription()).doesNotContain("secreto-interno");
    }

    @Test
    @DisplayName("Asigna el estado HTTP por defecto por codigo de error")
    void assignsDefaultStatusByErrorCode() {
        assertThat(GlobalExceptionHandler.defaultStatus(ErrorCode.APPLICATION_ID_REQUIRED))
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(GlobalExceptionHandler.defaultStatus(ErrorCode.INVALID_CREDENTIALS))
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(GlobalExceptionHandler.defaultStatus(ErrorCode.APPLICATION_INACTIVE))
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(GlobalExceptionHandler.defaultStatus(ErrorCode.PROVIDER_UNAVAILABLE))
                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(GlobalExceptionHandler.defaultStatus(ErrorCode.INTERNAL_ERROR))
                .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
