package com.monex.auth.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.monex.auth.common.security.PlaceholderSecretResolver;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/**
 * Pruebas del validador de perfil de ambiente y secretos obligatorios (AC-07, AC-08).
 *
 * <p>
 * Verifican el arranque fail-fast: sin perfil explicito o sin secreto obligatorio, el proceso aborta con un mensaje que
 * nombra el problema; nunca hay un valor por defecto inseguro.
 */
class EnvironmentProfileValidatorTest {

    private static final SecretsProperties SECRETS_PROPERTIES = new SecretsProperties();

    @Test
    @DisplayName("Acepta los tres perfiles de ambiente admitidos")
    void acceptsSupportedProfiles() {
        for (String profile : List.of("dev", "qa", "prod")) {
            EnvironmentProfileValidator validator = validatorFor(profile);

            assertThat(validator.validateProfile()).isEqualTo(profile);
        }
    }

    @Test
    @DisplayName("Falla con mensaje explicito si falta SPRING_PROFILES_ACTIVE")
    void failsWhenProfileIsMissing() {
        EnvironmentProfileValidator validator = validatorFor(null);

        assertThatThrownBy(validator::validateProfile).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SPRING_PROFILES_ACTIVE").hasMessageContaining("dev").hasMessageContaining("qa")
                .hasMessageContaining("prod");
    }

    @Test
    @DisplayName("Falla con mensaje explicito si el perfil no es valido")
    void failsWhenProfileIsNotSupported() {
        EnvironmentProfileValidator validator = validatorFor("staging");

        assertThatThrownBy(validator::validateProfile).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("staging").hasMessageContaining("Perfiles admitidos");
    }

    @Test
    @DisplayName("Falla con mensaje explicito si falta un secreto obligatorio")
    void failsWhenRequiredSecretIsMissing() {
        SecretsProperties properties = new SecretsProperties();
        properties.setRequired(Map.of("clave de firma", "token-signing-key-inexistente"));
        EnvironmentProfileValidator validator = new EnvironmentProfileValidator(
                new MockEnvironment().withProperty("spring.profiles.active", "dev"), properties,
                new PlaceholderSecretResolver(properties), new StubProperties());

        assertThatThrownBy(validator::validateRequiredSecrets)
                .isInstanceOf(PlaceholderSecretResolver.MissingSecretException.class)
                .hasMessageContaining("clave de firma").hasMessageContaining("token-signing-key-inexistente");
    }

    @Test
    @DisplayName("No falla si no hay secretos obligatorios declarados")
    void passesWhenNoRequiredSecrets() {
        EnvironmentProfileValidator validator = validatorFor("dev");

        validator.validateRequiredSecrets();
    }

    private EnvironmentProfileValidator validatorFor(String profile) {
        MockEnvironment environment = new MockEnvironment();
        if (profile != null) {
            environment.setActiveProfiles(profile);
        }
        return new EnvironmentProfileValidator(environment, SECRETS_PROPERTIES,
                new PlaceholderSecretResolver(SECRETS_PROPERTIES), new StubProperties());
    }
}
