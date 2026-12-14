package com.monex.auth.common.context;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas del contrato de contexto de solicitud (specs/modules 3.1).
 */
class RequestContextTest {

    @Test
    @DisplayName("Expone los datos de la solicitud")
    void exposesRequestData() {
        Instant now = Instant.now();
        RequestContext context = new RequestContext("banca-personas", "corr-123", now, "10.0.0.1");

        assertThat(context.applicationId()).isEqualTo("banca-personas");
        assertThat(context.correlationId()).isEqualTo("corr-123");
        assertThat(context.receivedAt()).isEqualTo(now);
        assertThat(context.clientIp()).isEqualTo("10.0.0.1");
    }

    @Test
    @DisplayName("Rechaza un correlationId vacio")
    void rejectsBlankCorrelationId() {
        assertThatThrownBy(() -> new RequestContext("app", "  ", Instant.now(), null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("correlationId");
    }

    @Test
    @DisplayName("Permite un instante de recepcion nulo (se completa con el actual)")
    void defaultsReceivedAt() {
        RequestContext context = new RequestContext("app", "corr-1", null, null);

        assertThat(context.receivedAt()).isNotNull();
        assertThat(context.clientIp()).isNull();
    }
}
