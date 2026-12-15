package com.monex.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades del stub de login de andamiaje (US-003).
 *
 * <p>
 * La bandera {@code monex.stub.login.enabled} expresa la intencion por ambiente: deshabilitada en la configuracion base
 * (y heredada por qa y prod) y habilitada solo en dev; con la bandera apagada el controlador no se registra y la ruta
 * responde 404 real (AC-05). El modo {@code monex.stub.standalone} es opt-in para arrancar el proceso en local sin
 * DataSource, sin Flyway/JPA y sin exigir {@code monex.secrets.required} (RNF-001): nunca se activa por omision.
 */
@ConfigurationProperties(prefix = "monex.stub")
public class StubProperties {

    /** Nombre canonico de la propiedad de modo standalone, para lecturas tempranas del Environment. */
    public static final String STANDALONE_PROPERTY = "monex.stub.standalone";

    /** Nombre canonico de la propiedad de habilitacion del endpoint stub. */
    public static final String LOGIN_ENABLED_PROPERTY = "monex.stub.login.enabled";

    private final Login login = new Login();

    private boolean standalone = false;

    public Login getLogin() {
        return login;
    }

    public boolean isStandalone() {
        return standalone;
    }

    public void setStandalone(boolean standalone) {
        this.standalone = standalone;
    }

    /**
     * Bandera del endpoint de andamiaje; el valor por defecto es deshabilitado y los perfiles qa y prod heredan el
     * estado seguro de la configuracion base (AC-05).
     */
    public static class Login {

        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
