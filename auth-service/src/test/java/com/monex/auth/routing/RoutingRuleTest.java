package com.monex.auth.routing;

import static org.assertj.core.api.Assertions.assertThat;

import com.monex.auth.common.dto.AuthenticationChannel;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de la regla de enrutamiento (specs/modules 3.1).
 */
class RoutingRuleTest {

    private static final RoutingRule RULE = new RoutingRule("banca-personas", AuthenticationChannel.WSO2,
            List.of("https://banca.monex.internal/auth/callback"), Set.of("urn:monex:banca-personas"),
            Duration.ofSeconds(900), true);

    @Test
    @DisplayName("Admite solo las URIs de retorno de la allowlist")
    void allowsOnlyRegisteredRedirectUris() {
        assertThat(RULE.allowsRedirectUri("https://banca.monex.internal/auth/callback")).isTrue();
        assertThat(RULE.allowsRedirectUri("https://otro.monex.internal/auth/callback")).isFalse();
        assertThat(RULE.allowsRedirectUri(null)).isFalse();
    }

    @Test
    @DisplayName("Expone canal, audiencia y TTL de la regla")
    void exposesRuleAttributes() {
        assertThat(RULE.channel()).isEqualTo(AuthenticationChannel.WSO2);
        assertThat(RULE.allowedAudiences()).containsExactly("urn:monex:banca-personas");
        assertThat(RULE.tokenTtl()).isEqualTo(Duration.ofSeconds(900));
        assertThat(RULE.active()).isTrue();
    }

    @Test
    @DisplayName("Normaliza colecciones nulas a colecciones vacias")
    void normalizesNullCollections() {
        RoutingRule empty = new RoutingRule("app", AuthenticationChannel.ENTRA_ID, null, null, null, false);

        assertThat(empty.redirectUris()).isEmpty();
        assertThat(empty.allowedAudiences()).isEmpty();
    }
}
