package com.monex.auth.config;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades del mecanismo de resolucion de secretos (specs/modules 3.3).
 *
 * <p>
 * La raiz de secretos montados y el prefijo de las variables de entorno inyectadas por OpenShift.
 */
@ConfigurationProperties(prefix = "monex.secrets")
public class SecretsProperties {

    /** Raiz donde OpenShift monta los secretos como archivos. */
    private String mountRoot = "/etc/monex/secrets";

    /** Prefijo de las variables de entorno con secretos inyectados. */
    private String envPrefix = "MONEX_SECRET_";

    /** Modo de resolucion por defecto: {@code file} (archivo montado) o {@code env} (variable). */
    private Mode defaultMode = Mode.FILE;

    /**
     * Secretos obligatorios del ambiente: nombre logico y referencia (nombre de Secret o ruta montada).
     *
     * <p>
     * Si alguno no resuelve, el arranque se aborta con mensaje explicito (RNF-001, AC-08).
     */
    private Map<String, String> required = new LinkedHashMap<>();

    public String getMountRoot() {
        return mountRoot;
    }

    public void setMountRoot(String mountRoot) {
        this.mountRoot = mountRoot;
    }

    public String getEnvPrefix() {
        return envPrefix;
    }

    public void setEnvPrefix(String envPrefix) {
        this.envPrefix = envPrefix;
    }

    public Mode getDefaultMode() {
        return defaultMode;
    }

    public void setDefaultMode(Mode defaultMode) {
        this.defaultMode = defaultMode;
    }

    public Map<String, String> getRequired() {
        return required;
    }

    public void setRequired(Map<String, String> required) {
        this.required = required == null ? new LinkedHashMap<>() : new LinkedHashMap<>(required);
    }

    /** Modo de resolucion de secretos. */
    public enum Mode {
        FILE,
        ENV
    }
}
