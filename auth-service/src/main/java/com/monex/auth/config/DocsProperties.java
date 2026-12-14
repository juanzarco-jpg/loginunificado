package com.monex.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades de la documentacion OpenAPI 3 del servicio (US-002, RF-001).
 *
 * <p>
 * La bandera {@code monex.docs.swagger-ui.enabled} expresa la intencion por ambiente: solo el perfil {@code dev} la
 * habilita. Los YAML reproducen la misma decision en {@code springdoc.api-docs.enabled} y
 * {@code springdoc.swagger-ui.enabled} para que el 404 en qa/prod sea real y no solo la ausencia de la interfaz.
 */
@ConfigurationProperties(prefix = "monex.docs")
public class DocsProperties {

    private final SwaggerUi swaggerUi = new SwaggerUi();

    public SwaggerUi getSwaggerUi() {
        return swaggerUi;
    }

    /**
     * Bandera de Swagger UI y del contrato OpenAPI servido; el valor por defecto es deshabilitado y los perfiles qa y
     * prod heredan el estado seguro de la configuracion base (RNF-003).
     */
    public static class SwaggerUi {

        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
