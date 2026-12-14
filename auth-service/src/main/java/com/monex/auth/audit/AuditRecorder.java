package com.monex.auth.audit;

import java.time.Instant;
import java.util.List;

/**
 * Contrato del registro centralizado de auditoria (specs/modules 4.3).
 *
 * <p>
 * La escritura nunca se descarta de forma silenciosa: si falla, el evento queda en cola para reintento (CB-11).
 */
public interface AuditRecorder {

    /**
     * Registra un evento de auditoria.
     *
     * @param event
     *            evento sanitizado
     */
    void record(AuditEvent event);

    /**
     * Consulta el registro de auditoria para la pantalla de administracion (RF-005).
     *
     * @param query
     *            filtros de consulta
     * @return eventos que cumplen los filtros
     */
    List<AuditEvent> query(AuditQuery query);

    /**
     * Filtros de consulta de auditoria.
     *
     * @param applicationId
     *            filtro por aplicacion
     * @param outcome
     *            filtro por desenlace
     * @param from
     *            limite inferior temporal
     * @param to
     *            limite superior temporal
     */
    record AuditQuery(String applicationId, AuditOutcome outcome, Instant from, Instant to) {
    }
}
