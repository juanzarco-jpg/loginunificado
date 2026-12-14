package com.monex.auth.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de los validadores de referencia a secretos y de client id (specs/modules 3.2).
 *
 * <p>
 * Verifican que una referencia nunca se confunda con un valor de secreto.
 */
class SecretRefAndClientIdValidatorTest {

    @Test
    @DisplayName("Acepta nombres de Secret validos y rutas montadas")
    void acceptsValidReferences() {
        assertThat(SecretRefValidator.isValidSecretName("token-signing-key-prod")).isTrue();
        assertThat(SecretRefValidator.validate("/etc/monex/secrets/token-signing-key"))
                .contains("/etc/monex/secrets/token-signing-key");
    }

    @Test
    @DisplayName("Rechaza referencias vacias, con espacios o mal formadas")
    void rejectsInvalidReferences() {
        assertThat(SecretRefValidator.validate(null)).isEmpty();
        assertThat(SecretRefValidator.validate("  ")).isEmpty();
        assertThat(SecretRefValidator.validate("clave con espacios")).isEmpty();
        assertThat(SecretRefValidator.validate("Token-Signing-Key")).isEmpty();
    }

    @Test
    @DisplayName("Acepta client ids validos y rechaza los que contienen espacios")
    void validatesClientId() {
        assertThat(ClientIdValidator.isValid("auth-facade-prod")).isTrue();
        assertThat(ClientIdValidator.isValid("auth facade")).isFalse();
        assertThat(ClientIdValidator.isValid("")).isFalse();
        assertThat(ClientIdValidator.isValid(null)).isFalse();
        assertThat(ClientIdValidator.isValid("a".repeat(ClientIdValidator.MAX_LENGTH + 1))).isFalse();
    }
}
