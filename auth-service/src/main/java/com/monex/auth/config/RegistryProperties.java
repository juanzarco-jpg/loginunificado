package com.monex.auth.config;

import jakarta.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propiedades tipadas de la Base de Datos Interna de Aplicaciones (specs/modules 3.3).
 *
 * <p>
 * La contrasena se referencia por Secret; la URL versionada no lleva credencial.
 */
@Validated
@ConfigurationProperties(prefix = "monex.registry")
public class RegistryProperties {

    /** Datos de acceso a la base de datos interna. */
    private Datasource datasource = new Datasource();

    /** Esquema donde vive el catalogo de aplicaciones. */
    @NotBlank
    private String schema = "registry";

    /** Habilita la ejecucion de las migraciones Flyway en el arranque. */
    private boolean flywayEnabled = true;

    /**
     * Hosts autorizados para las URIs de retorno del ambiente (specs/modules 3.2).
     */
    private List<String> allowedRedirectHosts = new ArrayList<>();

    /**
     * Permite el esquema {@code http} en las URIs de retorno: solo DEV (specs/modules 3.2).
     */
    private boolean allowHttpRedirects = false;

    public Datasource getDatasource() {
        return datasource;
    }

    public void setDatasource(Datasource datasource) {
        this.datasource = datasource;
    }

    public String getSchema() {
        return schema;
    }

    public void setSchema(String schema) {
        this.schema = schema;
    }

    public boolean isFlywayEnabled() {
        return flywayEnabled;
    }

    public void setFlywayEnabled(boolean flywayEnabled) {
        this.flywayEnabled = flywayEnabled;
    }

    public List<String> getAllowedRedirectHosts() {
        return allowedRedirectHosts;
    }

    public void setAllowedRedirectHosts(List<String> allowedRedirectHosts) {
        this.allowedRedirectHosts = allowedRedirectHosts == null
                ? new ArrayList<>()
                : new ArrayList<>(allowedRedirectHosts);
    }

    public boolean isAllowHttpRedirects() {
        return allowHttpRedirects;
    }

    public void setAllowHttpRedirects(boolean allowHttpRedirects) {
        this.allowHttpRedirects = allowHttpRedirects;
    }

    /** Conexion a la base de datos interna. */
    public static class Datasource {

        @NotBlank
        private String url;

        @NotBlank
        private String username;

        /** Nombre del Secret de OpenShift con la contrasena. */
        private String passwordSecretRef;

        /** Ruta del archivo montado con la contrasena. */
        private String passwordFile;

        private String driverClassName = "org.postgresql.Driver";

        private int maxPoolSize = 10;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPasswordSecretRef() {
            return passwordSecretRef;
        }

        public void setPasswordSecretRef(String passwordSecretRef) {
            this.passwordSecretRef = passwordSecretRef;
        }

        public String getPasswordFile() {
            return passwordFile;
        }

        public void setPasswordFile(String passwordFile) {
            this.passwordFile = passwordFile;
        }

        public String getDriverClassName() {
            return driverClassName;
        }

        public void setDriverClassName(String driverClassName) {
            this.driverClassName = driverClassName;
        }

        public int getMaxPoolSize() {
            return maxPoolSize;
        }

        public void setMaxPoolSize(int maxPoolSize) {
            this.maxPoolSize = maxPoolSize;
        }
    }
}
