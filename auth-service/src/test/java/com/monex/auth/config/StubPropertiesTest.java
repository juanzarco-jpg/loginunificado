package com.monex.auth.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.monex.auth.common.security.PlaceholderSecretResolver;

import java.io.IOException;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.mock.env.MockEnvironment;

/**
 * Pruebas de las propiedades del stub de login (US-003, AC-05; SCN-005).
 *
 * <p>
 * Verifican los valores por defecto seguros (deshabilitado y no standalone), el binding de {@code monex.stub.*}, los
 * nombres de propiedad del contrato de configuracion y que el modo standalone omite la exigencia de secretos
 * obligatorios durante el arranque.
 */
class StubPropertiesTest {

    @Test
    @DisplayName("Los valores por defecto son seguros: stub deshabilitado y standalone apagado")
    void defaultsAreSecure() {
        StubProperties properties = new StubProperties();

        assertThat(properties.getLogin().isEnabled()).isFalse();
        assertThat(properties.isStandalone()).isFalse();
    }

    @Test
    @DisplayName("El binding de monex.stub.* respeta los valores configurados")
    void bindsConfiguredValues() {
        MapConfigurationPropertySource source = new MapConfigurationPropertySource(
                Map.of("monex.stub.login.enabled", "true", "monex.stub.standalone", "true"));

        StubProperties properties = new Binder(source).bind("monex.stub", Bindable.of(StubProperties.class)).get();

        assertThat(properties.getLogin().isEnabled()).isTrue();
        assertThat(properties.isStandalone()).isTrue();
    }

    @Test
    @DisplayName("Los nombres de propiedad coinciden con el contrato de configuracion")
    void propertyNamesMatchContract() {
        assertThat(StubProperties.LOGIN_ENABLED_PROPERTY).isEqualTo("monex.stub.login.enabled");
        assertThat(StubProperties.STANDALONE_PROPERTY).isEqualTo("monex.stub.standalone");
    }

    @Test
    @DisplayName("El modo standalone omite la exigencia de secretos obligatorios")
    void standaloneSkipsRequiredSecrets() {
        SecretsProperties secrets = new SecretsProperties();
        secrets.setRequired(Map.of("clave de firma", "token-signing-key-inexistente"));

        StubProperties standalone = new StubProperties();
        standalone.setStandalone(true);
        EnvironmentProfileValidator validator = new EnvironmentProfileValidator(
                new MockEnvironment().withProperty("spring.profiles.active", "dev"), secrets,
                new PlaceholderSecretResolver(secrets), standalone);

        assertThatCode(validator::validateRequiredSecrets).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("La base deja el stub deshabilitado, dev lo habilita y qa/prod lo heredan")
    void stubFlagsPerProfileMatchContract() throws IOException {
        Properties base = load("application.yml");
        assertThat(base.getProperty("monex.stub.login.enabled")).isEqualTo("false");
        assertThat(base.getProperty("monex.stub.standalone")).isEqualTo("false");

        Properties dev = load("application-dev.yml");
        assertThat(dev.getProperty("monex.stub.login.enabled")).isEqualTo("true");
        assertThat(dev.getProperty("monex.stub.standalone", "heredado-false")).isEqualTo("heredado-false");

        assertThat(load("application-qa.yml").getProperty("monex.stub.login.enabled", "heredado-false"))
                .isEqualTo("heredado-false");
        assertThat(load("application-prod.yml").getProperty("monex.stub.login.enabled", "heredado-false"))
                .isEqualTo("heredado-false");
    }

    private Properties load(String resource) throws IOException {
        Properties properties = new Properties();
        for (org.springframework.core.env.PropertySource<?> source : new org.springframework.boot.env.YamlPropertySourceLoader()
                .load(resource, new org.springframework.core.io.ClassPathResource(resource))) {
            if (source instanceof org.springframework.core.env.EnumerablePropertySource<?> enumerable) {
                for (String name : enumerable.getPropertyNames()) {
                    Object value = enumerable.getProperty(name);
                    if (value != null) {
                        properties.put(name, String.valueOf(value));
                    }
                }
            }
        }
        return properties;
    }

    @Test
    @DisplayName("Fuera del modo standalone la exigencia de secretos obligatorios se mantiene")
    void nonStandaloneStillRequiresSecrets() {
        SecretsProperties secrets = new SecretsProperties();
        secrets.setRequired(Map.of("clave de firma", "token-signing-key-inexistente"));

        EnvironmentProfileValidator validator = new EnvironmentProfileValidator(
                new MockEnvironment().withProperty("spring.profiles.active", "dev"), secrets,
                new PlaceholderSecretResolver(secrets), new StubProperties());

        assertThatThrownBy(validator::validateRequiredSecrets)
                .isInstanceOf(PlaceholderSecretResolver.MissingSecretException.class)
                .hasMessageContaining("token-signing-key-inexistente");
    }
}
