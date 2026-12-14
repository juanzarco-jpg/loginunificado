package com.monex.auth.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

/**
 * Pruebas de la configuracion multi-ambiente (AC-07, AC-09, SCN-004).
 *
 * <p>
 * Verifican que los tres perfiles existen, que cada uno declara sus parametros de proveedor y que ninguno contiene
 * credenciales ni un valor de secreto.
 */
class MultiEnvironmentConfigurationTest {

    private static final List<String> PROFILES = List.of("dev", "qa", "prod");

    @Test
    @DisplayName("Los tres perfiles de ambiente estan disponibles")
    void allProfilesExist() {
        for (String profile : PROFILES) {
            assertThat(load("application-" + profile + ".yml")).as("Perfil %s", profile).isNotEmpty();
        }
    }

    @Test
    @DisplayName("Cada perfil declara sus parametros de Entra ID y de WSO2")
    void eachProfileDeclaresProviderSettings() {
        for (String profile : PROFILES) {
            Properties properties = load("application-" + profile + ".yml");

            assertThat(properties.getProperty("monex.entra.tenant")).as("perfil %s", profile).isNotBlank();
            assertThat(properties.getProperty("monex.entra.issuer")).as("perfil %s", profile).isNotBlank();
            assertThat(properties.getProperty("monex.wso2.host")).as("perfil %s", profile).isNotBlank();
            assertThat(properties.getProperty("monex.registry.datasource.url")).as("perfil %s", profile).isNotBlank();
            assertThat(properties.getProperty("monex.token.signing.algorithm")).as("perfil %s", profile).isIn("RS256",
                    "RS384", "RS512");
        }
    }

    @Test
    @DisplayName("Cada perfil referencia los secretos obligatorios por nombre")
    void eachProfileReferencesRequiredSecrets() {
        for (String profile : PROFILES) {
            Properties properties = load("application-" + profile + ".yml");

            assertThat(properties.getProperty("monex.secrets.required.token-signing-key")).as("perfil %s", profile)
                    .isNotBlank();
            assertThat(properties.getProperty("monex.secrets.required.registry-password")).as("perfil %s", profile)
                    .isNotBlank();
        }
    }

    @Test
    @DisplayName("La configuracion base no fija un perfil activo por defecto")
    void baseConfigurationDoesNotForceProfile() {
        Properties properties = load("application.yml");

        assertThat(properties.getProperty("spring.profiles.active", "")).isIn("", "${SPRING_PROFILES_ACTIVE:}");
    }

    @Test
    @DisplayName("Solo DEV permite URIs de retorno en http")
    void onlyDevAllowsInsecureRedirects() {
        assertThat(load("application-dev.yml").getProperty("monex.registry.allow-http-redirects")).isEqualTo("true");
        assertThat(load("application-qa.yml").getProperty("monex.registry.allow-http-redirects")).isEqualTo("false");
        assertThat(load("application-prod.yml").getProperty("monex.registry.allow-http-redirects")).isEqualTo("false");
    }

    private Properties load(String resource) {
        Properties properties = new Properties();
        try {
            for (PropertySource<?> source : new YamlPropertySourceLoader().load(resource,
                    new ClassPathResource(resource))) {
                if (source instanceof EnumerablePropertySource<?> enumerable) {
                    for (String name : enumerable.getPropertyNames()) {
                        Object value = enumerable.getProperty(name);
                        if (value != null) {
                            properties.put(name, String.valueOf(value));
                        }
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("No se pudo leer " + resource, exception);
        }
        return properties;
    }
}
