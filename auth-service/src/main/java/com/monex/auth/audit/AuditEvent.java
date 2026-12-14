package com.monex.auth.audit;

import com.monex.auth.common.dto.AuthenticationChannel;

import java.util.Map;

/**
 * Evento de auditoria sanitizado (specs/modules 3.1).
 *
 * <p>
 * Nunca contiene contrasenas, tokens completos ni valores de secretos: solo referencias y metadatos no sensibles
 * (RNF-001, specs/architecture 12.6).
 *
 * @param correlationId
 *            identificador de correlación
 * @param applicationId
 *            aplicacion cliente, nula si no existe en el catalogo
 * @param channel
 *            canal de autenticacion
 * @param outcome
 *            desenlace del intento
 * @param failureReason
 *            motivo del fallo, sin datos sensibles
 * @param subjectRef
 *            referencia al sujeto, nunca la contrasena ni el token
 * @param clientIp
 *            direccion IP de origen
 * @param durationMs
 *            duracion del intento en milisegundos
 * @param metadata
 *            contexto adicional no sensible
 */
public record AuditEvent(String correlationId, String applicationId, AuthenticationChannel channel,
        AuditOutcome outcome, String failureReason, String subjectRef, String clientIp, Long durationMs,
        Map<String, Object> metadata) {

    public AuditEvent {
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}
