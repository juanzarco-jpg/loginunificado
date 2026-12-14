package com.monex.auth.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propiedades tipadas del registro de auditoria (specs/modules 3.3).
 *
 * <p>
 * El destino y la retencion siguen abiertos (OQ-006); en Fase 1 la auditoria vive en el esquema {@code audit} de la
 * misma base interna.
 */
@Validated
@ConfigurationProperties(prefix = "monex.audit")
public class AuditProperties {

    @NotBlank
    private String schema = "audit";

    /** Habilita la escritura de eventos de auditoria. */
    private boolean enabled = true;

    /** Numero maximo de reintentos de la cola local (CB-11). */
    @Min(0)
    private int maxRetries = 5;

    /** Retencion de los eventos, en dias (OQ-006). */
    @Min(1)
    private int retentionDays = 365;

    public String getSchema() {
        return schema;
    }

    public void setSchema(String schema) {
        this.schema = schema;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public int getRetentionDays() {
        return retentionDays;
    }

    public void setRetentionDays(int retentionDays) {
        this.retentionDays = retentionDays;
    }
}
