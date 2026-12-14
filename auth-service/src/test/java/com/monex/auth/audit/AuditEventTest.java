package com.monex.auth.audit;

import static org.assertj.core.api.Assertions.assertThat;

import com.monex.auth.common.dto.AuthenticationChannel;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas del evento de auditoria sanitizado (specs/modules 3.1).
 *
 * <p>
 * El evento es inmutable y su metadato se copia defensivamente.
 */
class AuditEventTest {

    @Test
    @DisplayName("Normaliza un metadato nulo a mapa vacio")
    void normalizesNullMetadata() {
        AuditEvent event = new AuditEvent("corr-1", "banca-personas", AuthenticationChannel.WSO2, AuditOutcome.SUCCESS,
                null, "user-1", "10.0.0.1", 120L, null);

        assertThat(event.metadata()).isEmpty();
    }

    @Test
    @DisplayName("Copia el metadato de forma defensiva")
    void copiesMetadataDefensively() {
        Map<String, Object> mutable = new HashMap<>();
        mutable.put("attempt", 1);
        AuditEvent event = new AuditEvent("corr-1", "banca-personas", AuthenticationChannel.ENTRA_ID,
                AuditOutcome.INVALID_CREDENTIALS, "credenciales invalidas", "user-2", null, 90L, mutable);
        mutable.put("attempt", 99);

        assertThat(event.metadata()).containsEntry("attempt", 1);
    }
}
