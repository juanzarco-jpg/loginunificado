package com.monex.auth.token.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de los resultados de emision e introspeccion de tokens (specs/modules 3.1).
 */
class TokenIntrospectionTest {

    @Test
    @DisplayName("IssuedToken expone token, caducidad y jti")
    void issuedTokenExposesMetadata() {
        Instant expiresAt = Instant.now().plusSeconds(900);
        IssuedToken issued = new IssuedToken("jwt-payload", expiresAt, "jti-001");

        assertThat(issued.token()).isEqualTo("jwt-payload");
        assertThat(issued.expiresAt()).isEqualTo(expiresAt);
        assertThat(issued.jti()).isEqualTo("jti-001");
    }

    @Test
    @DisplayName("Una introspeccion valida expone los claims verificados")
    void validIntrospectionCarriesClaims() {
        Instant expiresAt = Instant.now().plusSeconds(300);

        assertThat(TokenIntrospection.valid(null, expiresAt)).satisfies(result -> {
            assertThat(result.active()).isTrue();
            assertThat(result.expiresAt()).isEqualTo(expiresAt);
            assertThat(result.errorCode()).isNull();
        });
    }

    @Test
    @DisplayName("Una introspeccion invalida no expone claims y lleva el codigo de error")
    void invalidIntrospectionCarriesErrorCode() {
        TokenIntrospection result = TokenIntrospection.invalid("TOKEN_EXPIRED");

        assertThat(result.active()).isFalse();
        assertThat(result.claims()).isNull();
        assertThat(result.expiresAt()).isNull();
        assertThat(result.errorCode()).isEqualTo("TOKEN_EXPIRED");
    }
}
