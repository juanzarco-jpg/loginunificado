package com.monex.auth.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Guardian del modo standalone del stub de login (US-003).
 *
 * <p>
 * {@code monex.stub.standalone=true} es un opt-in exclusivo del arranque local: permite iniciar el proceso sin
 * DataSource (sin Flyway ni JPA) y sin exigir {@code monex.secrets.required} para poder invocar el endpoint stub sin
 * base de datos ni secretos. Como es una desviacion deliberada del arranque fail-fast de specs/architecture 4.3, queda
 * registrada en el log al inicio del proceso y no se activa por omision en ningun ambiente.
 */
@Component
public class EnvironmentStartupGuard {

    private static final Logger log = LoggerFactory.getLogger(EnvironmentStartupGuard.class);

    private final Environment environment;
    private final StubProperties stubProperties;

    public EnvironmentStartupGuard(Environment environment, StubProperties stubProperties) {
        this.environment = environment;
        this.stubProperties = stubProperties;
    }

    /**
     * Resuelve el modo standalone en el arranque y deja constancia de su activacion.
     *
     * @return true si el proceso arranca en modo standalone
     */
    @PostConstruct
    public boolean resolveStandalone() {
        boolean standalone = stubProperties.isStandalone()
                || Boolean.parseBoolean(environment.getProperty(StubProperties.STANDALONE_PROPERTY, "false"));
        if (standalone) {
            log.warn("stub_standalone activado: arranque sin DataSource (sin Flyway/JPA) y sin exigir "
                    + "monex.secrets.required; uso exclusivo de desarrollo local, nunca de ambientes desplegados");
        }
        return standalone;
    }
}
