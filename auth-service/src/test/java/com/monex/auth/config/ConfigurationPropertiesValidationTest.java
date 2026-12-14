package com.monex.auth.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

/**
 * Pruebas de binding y validacion de las clases {@code @ConfigurationProperties} (AC-08, SCN-010).
 *
 * <p>
 * Verifican que los campos obligatorios no tienen valor por defecto, que su ausencia dispara un error de validacion y
 * que ningun valor por defecto es un secreto o una URL de produccion.
 */
class ConfigurationPropertiesValidationTest {

    @Test
    @DisplayName("Los campos obligatorios de monex.entra no tienen valor por defecto")
    void entraMandatoryFieldsHaveNoDefault() {
        EntraIdProperties properties = new EntraIdProperties();

        assertThat(properties.getTenant()).isNull();
        assertThat(properties.getClientId()).isNull();
        assertThat(properties.getIssuer()).isNull();
        assertThat(properties.getJwkSetUri()).isNull();
        assertThat(properties.getAuthorizationEndpoint()).isNull();
        assertThat(properties.getTokenEndpoint()).isNull();
    }

    @Test
    @DisplayName("Los campos obligatorios de monex.wso2 no tienen valor por defecto")
    void wso2MandatoryFieldsHaveNoDefault() {
        Wso2Properties properties = new Wso2Properties();

        assertThat(properties.getHost()).isNull();
        assertThat(properties.getSamlEntityId()).isNull();
        assertThat(properties.getSamlIdpSsoUrl()).isNull();
    }

    @Test
    @DisplayName("Los campos obligatorios de monex.registry y monex.token.signing no tienen valor por defecto")
    void registryAndSigningMandatoryFieldsHaveNoDefault() {
        RegistryProperties registry = new RegistryProperties();
        TokenSigningProperties signing = new TokenSigningProperties();

        assertThat(registry.getDatasource().getUrl()).isNull();
        assertThat(registry.getDatasource().getUsername()).isNull();
        assertThat(registry.getDatasource().getPasswordSecretRef()).isNull();
        assertThat(signing.getIssuer()).isNull();
        assertThat(signing.getKeyId()).isNull();
    }

    @Test
    @DisplayName("Los valores por defecto son neutros y no sensibles")
    void defaultsAreNeutral() {
        RegistryProperties registry = new RegistryProperties();
        TokenSigningProperties signing = new TokenSigningProperties();
        AuditProperties audit = new AuditProperties();

        assertThat(registry.getSchema()).isEqualTo("registry");
        assertThat(signing.getAlgorithm()).isEqualTo("RS256");
        assertThat(signing.getDefaultTtlSeconds()).isEqualTo(900);
        assertThat(audit.getSchema()).isEqualTo("audit");
        assertThat(registry.getDatasource().getPasswordSecretRef()).isNull();
        assertThat(registry.getDatasource().getUrl()).isNull();
    }

    @Test
    @DisplayName("El binding de monex.entra exige tenant, client-id, issuer y endpoints")
    void bindingFailsWhenMandatoryPropertiesAreMissing() {
        Map<String, Object> source = new HashMap<>();
        source.put("monex.entra.tenant", "monex-dev");

        EntraIdProperties properties = bind("monex.entra", EntraIdProperties.class, source);

        assertThat(properties.getTenant()).isEqualTo("monex-dev");
        assertThatThrownBy(() -> validate(properties)).isInstanceOf(ConstraintViolationException.class)
                .satisfies(exception -> {
                    Set<ConstraintViolation<?>> violations = ((ConstraintViolationException) exception)
                            .getConstraintViolations();
                    assertThat(violations).extracting(violation -> violation.getPropertyPath().toString())
                            .contains("clientId", "issuer", "jwkSetUri");
                });
    }

    @Test
    @DisplayName("El algoritmo de firma fuera del conjunto soportado se rechaza")
    void rejectsUnsupportedSigningAlgorithm() {
        TokenSigningProperties properties = new TokenSigningProperties();
        properties.setAlgorithm("HS256");

        assertThatThrownBy(() -> validate(properties)).isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("algoritmo");
    }

    private <T> T bind(String prefix, Class<T> type, Map<String, Object> source) {
        Binder binder = new Binder(new MapConfigurationPropertySource(source));
        return binder.bind(prefix, Bindable.of(type)).orElseGet(() -> {
            try {
                return type.getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        });
    }

    private <T> void validate(T instance) {
        LocalValidatorFactoryBean validatorFactory = new LocalValidatorFactoryBean();
        validatorFactory.afterPropertiesSet();
        Validator validator = validatorFactory;
        Set<ConstraintViolation<T>> violations = validator.validate(instance);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }
}
