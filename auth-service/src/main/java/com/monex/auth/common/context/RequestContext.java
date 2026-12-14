package com.monex.auth.common.context;

import java.time.Instant;

/**
 * Contexto de correlación propagado por toda la cadena (specs/modules 3.1).
 *
 * @param applicationId
 *            identificador de la aplicación cliente
 * @param correlationId
 *            identificador de correlación extremo a extremo (UUID)
 * @param receivedAt
 *            instante de recepción de la solicitud
 * @param clientIp
 *            dirección IP de origen, puede ser nula en invocaciones internas
 */
public record RequestContext(String applicationId, String correlationId, Instant receivedAt, String clientIp) {

    public RequestContext {
        if (correlationId == null || correlationId.isBlank()) {
            throw new IllegalArgumentException("correlationId es obligatorio");
        }
        if (receivedAt == null) {
            receivedAt = Instant.now();
        }
    }
}
