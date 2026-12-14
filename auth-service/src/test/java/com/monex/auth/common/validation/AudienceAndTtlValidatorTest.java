package com.monex.auth.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de los validadores de audiencia y TTL (specs/modules 3.2).
 */
class AudienceAndTtlValidatorTest {

    @Test
    @DisplayName("Acepta audiencias con formato URN o URI")
    void acceptsValidAudiences() {
        assertThat(AudienceValidator.isValidAudience("urn:monex:banca-personas")).isTrue();
        assertThat(AudienceValidator.isValidAudience("https://banca.monex.internal")).isTrue();
    }

    @Test
    @DisplayName("Rechaza audiencias vacias, nulas o mal formadas")
    void rejectsInvalidAudiences() {
        assertThat(AudienceValidator.isValidAudience(null)).isFalse();
        assertThat(AudienceValidator.isValidAudience("  ")).isFalse();
        assertThat(AudienceValidator.isValidAudience("banca")).isFalse();
        assertThat(AudienceValidator.isValidAudience("urn:")).isFalse();
    }

    @Test
    @DisplayName("Rechaza un conjunto de audiencias vacio")
    void rejectsEmptyAudienceSet() {
        assertThat(AudienceValidator.isValid(Set.of())).isFalse();
        assertThat(AudienceValidator.isValid(List.of("urn:monex:banca-personas"))).isTrue();
    }

    @Test
    @DisplayName("Acepta TTL entre 60 y 3600 segundos")
    void acceptsTtlInRange() {
        assertThat(TokenTtlValidator.isValid(Duration.ofSeconds(60))).isTrue();
        assertThat(TokenTtlValidator.isValid(Duration.ofSeconds(900))).isTrue();
        assertThat(TokenTtlValidator.isValid(Duration.ofSeconds(3600))).isTrue();
    }

    @Test
    @DisplayName("Rechaza TTL fuera de rango, nulos o no positivos")
    void rejectsTtlOutOfRange() {
        assertThat(TokenTtlValidator.isValid(Duration.ofSeconds(59))).isFalse();
        assertThat(TokenTtlValidator.isValid(Duration.ofSeconds(3601))).isFalse();
        assertThat(TokenTtlValidator.isValid(Duration.ZERO)).isFalse();
        assertThat(TokenTtlValidator.isValid(null)).isFalse();
    }
}
