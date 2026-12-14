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
 * Pruebas de la coherencia de las claves de documentacion OpenAPI 3 por perfil (US-002, AC-02, AC-07; SCN-003).
 *
 * <p>
 * Verifica, sobre los YAML reales del classpath, que la base deja la documentacion deshabilitada, que qa y prod la
 * heredan, que solo dev la habilita y que {@link DocsProperties} expone el default seguro.
 */
class DocsConfigurationTest {

    private static final List<String> INHERITING_PROFILES = List.of("qa", "prod");

    @Test
    @DisplayName("La configuracion base deja la documentacion deshabilitada por defecto")
    void baseConfigurationDisablesDocumentation() {
        Properties properties = load("application.yml");

        assertThat(properties.getProperty("monex.docs.swagger-ui.enabled")).isEqualTo("false");
        assertThat(properties.getProperty("springdoc.api-docs.enabled")).isEqualTo("false");
        assertThat(properties.getProperty("springdoc.swagger-ui.enabled")).isEqualTo("false");
    }

    @Test
    @DisplayName("QA y PROD heredan la documentacion deshabilitada de la base")
    void qaAndProdInheritDisabledDocumentation() {
        for (String profile : INHERITING_PROFILES) {
            Properties properties = load("application-" + profile + ".yml");

            assertThat(properties.getProperty("monex.docs.swagger-ui.enabled", "false")).as("perfil %s", profile)
                    .isEqualTo("false");
            assertThat(properties.getProperty("springdoc.api-docs.enabled", "false")).as("perfil %s", profile)
                    .isEqualTo("false");
            assertThat(properties.getProperty("springdoc.swagger-ui.enabled", "false")).as("perfil %s", profile)
                    .isEqualTo("false");
        }
    }

    @Test
    @DisplayName("Solo DEV habilita la documentacion OpenAPI 3")
    void onlyDevEnablesDocumentation() {
        Properties properties = load("application-dev.yml");

        assertThat(properties.getProperty("monex.docs.swagger-ui.enabled")).isEqualTo("true");
        assertThat(properties.getProperty("springdoc.api-docs.enabled")).isEqualTo("true");
        assertThat(properties.getProperty("springdoc.swagger-ui.enabled")).isEqualTo("true");
    }

    @Test
    @DisplayName("DocsProperties expone swagger-ui.enabled con valor por defecto false")
    void docsPropertiesDefaultsToDisabled() {
        assertThat(new DocsProperties().getSwaggerUi().isEnabled()).isFalse();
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
