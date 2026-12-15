package com.monex.auth.config;

import com.monex.auth.common.security.PlaceholderSecretResolver;

import jakarta.annotation.PostConstruct;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Validador del perfil de ambiente y de los secretos obligatorios (specs/architecture 4.2 y 4.3).
 *
 * <p>
 * Reglas de arranque fail-fast (specs/modules 3.4.1 y 3.4.2):
 * <ul>
 * <li>{@code SPRING_PROFILES_ACTIVE} debe estar definida y ser uno de {@code dev}, {@code qa}, {@code prod}: nunca se
 * deduce por heuristica.</li>
 * <li>Si falta un secreto obligatorio, el arranque se aborta con mensaje explicito; nunca hay un valor por defecto
 * inseguro.</li>
 * <li>Con {@code monex.stub.standalone=true} (US-003, opt-in de desarrollo local) se omite la exigencia de secretos
 * obligatorios: el proceso arranca sin base de datos ni secretos para invocar el endpoint stub.</li>
 * </ul>
 */
@Component
public class EnvironmentProfileValidator {

    private static final Logger log = LoggerFactory.getLogger(EnvironmentProfileValidator.class);

    /** Perfiles de ambiente admitidos. */
    public static final List<String> SUPPORTED_PROFILES = List.of("dev", "qa", "prod");

    private final Environment environment;
    private final SecretsProperties secretsProperties;
    private final PlaceholderSecretResolver secretResolver;

    private final StubProperties stubProperties;

    public EnvironmentProfileValidator(Environment environment, SecretsProperties secretsProperties,
            PlaceholderSecretResolver secretResolver, StubProperties stubProperties) {
        this.environment = environment;
        this.secretsProperties = secretsProperties;
        this.secretResolver = secretResolver;
        this.stubProperties = stubProperties;
    }

    /**
     * Verifica perfil y secretos durante la creacion del contexto: si algo falta, el arranque aborta, salvo en modo
     * standalone (US-003), que omite la exigencia de secretos para el arranque local sin base de datos.
     */
    @PostConstruct
    public void validateOnStartup() {
        String profile = validateProfile();
        validateRequiredSecrets();
        log.info("config_validada profile={} active_profiles={}", profile,
                Arrays.toString(environment.getActiveProfiles()));
    }

    /**
     * Verifica el perfil activo.
     *
     * @return el perfil activo
     * @throws IllegalStateException
     *             si el perfil no esta definido o no es admitido
     */
    public String validateProfile() {
        String[] activeProfiles = environment.getActiveProfiles();
        if (activeProfiles.length == 0) {
            throw new IllegalStateException("SPRING_PROFILES_ACTIVE no esta definida. Perfiles admitidos: "
                    + String.join(", ", SUPPORTED_PROFILES) + ". El perfil nunca se deduce por heuristica.");
        }
        for (String profile : activeProfiles) {
            if (!SUPPORTED_PROFILES.contains(profile)) {
                throw new IllegalStateException("Perfil de ambiente invalido: '" + profile + "'. Perfiles admitidos: "
                        + String.join(", ", SUPPORTED_PROFILES) + ".");
            }
        }
        return activeProfiles[0];
    }

    /**
     * Verifica que todos los secretos obligatorios del ambiente resuelvan.
     *
     * @throws PlaceholderSecretResolver.MissingSecretException
     *             si falta algun secreto obligatorio
     */
    public void validateRequiredSecrets() {
        if (stubProperties.isStandalone()) {
            log.info("stub_standalone activo: se omite la exigencia de monex.secrets.required (US-003)");
            return;
        }
        secretsProperties.getRequired()
                .forEach((description, reference) -> secretResolver.require(reference, description));
    }
}
