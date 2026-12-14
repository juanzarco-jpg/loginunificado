package com.monex.auth.registry;

import java.time.Instant;
import java.util.Map;

/**
 * Entrada del historial versionado del catalogo (specs/architecture 10.2).
 *
 * @param applicationId
 *            aplicacion modificada
 * @param snapshot
 *            estado anterior, sin valores de secreto
 * @param changedAt
 *            instante del cambio
 * @param changedBy
 *            identidad del operador
 */
public record ApplicationHistoryView(String applicationId, Map<String, Object> snapshot, Instant changedAt,
        String changedBy) {

    public ApplicationHistoryView {
        snapshot = snapshot == null ? Map.of() : Map.copyOf(snapshot);
    }
}
