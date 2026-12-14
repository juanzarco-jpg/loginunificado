package com.monex.auth.token.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.monex.auth.common.dto.AuthenticationChannel;

import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas del modelo canonico de claims (specs/modules 3.1).
 */
class CanonicalClaimsTest {

    @Test
    @DisplayName("Detecta la autenticacion multifactor por el claim amr")
    void detectsMultiFactorAuthentication() {
        CanonicalClaims withMfa = new CanonicalClaims("u1", "Usuario", "u@monex.internal", "u@monex.internal",
                Set.of("Trader"), Set.of("pwd", "mfa"), AuthenticationChannel.ENTRA_ID, "banca-personas");
        CanonicalClaims withoutMfa = new CanonicalClaims("u1", "Usuario", "u@monex.internal", "u@monex.internal",
                Set.of("Trader"), Set.of("pwd"), AuthenticationChannel.ENTRA_ID, "banca-personas");

        assertThat(withMfa.multiFactorAuthenticated()).isTrue();
        assertThat(withoutMfa.multiFactorAuthenticated()).isFalse();
    }

    @Test
    @DisplayName("Normaliza colecciones nulas a colecciones vacias")
    void normalizesNullCollections() {
        CanonicalClaims claims = new CanonicalClaims("u1", "Usuario", null, null, null, null, null, null);

        assertThat(claims.roles()).isEmpty();
        assertThat(claims.amr()).isEmpty();
        assertThat(claims.channel()).isNull();
    }
}
