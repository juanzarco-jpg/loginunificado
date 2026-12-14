package com.monex.auth.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas del validador compartido de la URI de retorno (specs/modules 3.2).
 */
class RedirectUriValidatorTest {

    private static final Set<String> HOSTS = Set.of("banca.monex.internal", "localhost");

    private final RedirectUriValidator prodValidator = new RedirectUriValidator(HOSTS, false);
    private final RedirectUriValidator devValidator = new RedirectUriValidator(HOSTS, true);

    @Test
    @DisplayName("Acepta una URI https con host en la allowlist")
    void acceptsAllowedHttpsUri() {
        assertThat(prodValidator.isValid("https://banca.monex.internal/auth/callback")).isTrue();
    }

    @Test
    @DisplayName("Rechaza un host fuera de la allowlist")
    void rejectsHostNotAllowed() {
        assertThat(prodValidator.isValid("https://atacante.example/auth/callback")).isFalse();
    }

    @Test
    @DisplayName("Rechaza esquemas distintos de https (http solo en DEV)")
    void rejectsSchemeOutsideEnvironment() {
        assertThat(prodValidator.isValid("http://banca.monex.internal/auth/callback")).isFalse();
        assertThat(devValidator.isValid("http://localhost:8080/auth/callback")).isTrue();
    }

    @Test
    @DisplayName("Rechaza fragmentos y comodines")
    void rejectsFragmentAndWildcard() {
        assertThat(prodValidator.isValid("https://banca.monex.internal/auth/callback#token")).isFalse();
        assertThat(prodValidator.isValid("https://*.monex.internal/auth/callback")).isFalse();
    }

    @Test
    @DisplayName("Rechaza URIs no absolutas, vacias o invalidas")
    void rejectsNonAbsoluteOrMalformed() {
        assertThat(prodValidator.isValid("/auth/callback")).isFalse();
        assertThat(prodValidator.isValid("")).isFalse();
        assertThat(prodValidator.isValid(null)).isFalse();
        assertThat(prodValidator.isValid("ht tp://banca.monex.internal")).isFalse();
    }
}
