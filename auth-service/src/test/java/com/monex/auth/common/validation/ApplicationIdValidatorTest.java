package com.monex.auth.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas del validador compartido de {@code application_id} (specs/modules 3.2).
 */
class ApplicationIdValidatorTest {

    @Test
    @DisplayName("Acepta identificadores validos y los normaliza a minusculas")
    void acceptsValidIdentifiers() {
        assertThat(ApplicationIdValidator.normalize("banca-personas")).contains("banca-personas");
        assertThat(ApplicationIdValidator.normalize("BANCA-Personas")).contains("banca-personas");
        assertThat(ApplicationIdValidator.normalize("  fx-admin  ")).contains("fx-admin");
    }

    @ParameterizedTest
    @DisplayName("Rechaza identificadores con formato invalido")
    @ValueSource(strings = {"ab", "-banca", "banca_personas", "banca personas", "b", "banca.personas"})
    void rejectsInvalidIdentifiers(String raw) {
        assertThat(ApplicationIdValidator.isValid(raw)).isFalse();
    }

    @Test
    @DisplayName("Rechaza nulo y vacio")
    void rejectsNullAndBlank() {
        assertThat(ApplicationIdValidator.normalize(null)).isEmpty();
        assertThat(ApplicationIdValidator.normalize("   ")).isEmpty();
    }

    @Test
    @DisplayName("Acepta el limite superior de longitud (64 caracteres)")
    void acceptsMaximumLength() {
        String raw = "a".repeat(64);
        assertThat(ApplicationIdValidator.isValid(raw)).isTrue();
        assertThat(ApplicationIdValidator.isValid("a".repeat(65))).isFalse();
    }
}
