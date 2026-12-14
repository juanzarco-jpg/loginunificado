package com.monex.auth.common.error;

import java.time.Instant;

/**
 * Sobre de error uniforme de la API interna (specs/architecture 15.5).
 *
 * @param error
 *            codigo de error estable
 * @param errorDescription
 *            descripcion apta para el cliente, sin revelar la existencia de aplicaciones
 * @param correlationId
 *            identificador de correlación de la solicitud
 * @param timestamp
 *            instante de emision del error
 */
public record ApiErrorResponse(ErrorCode error, String errorDescription, String correlationId, Instant timestamp) {

    public static ApiErrorResponse of(ErrorCode error, String description, String correlationId) {
        return new ApiErrorResponse(error, description, correlationId, Instant.now());
    }
}
