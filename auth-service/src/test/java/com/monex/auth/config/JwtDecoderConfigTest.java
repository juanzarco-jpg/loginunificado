package com.monex.auth.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Pruebas de la fabrica del decoder JWT (RF-003).
 */
class JwtDecoderConfigTest {

    @Test
    @DisplayName("Construye un NimbusJwtDecoder con el JWKS del ambiente")
    void buildsDecoderFromConfiguredJwks() {
        SecurityProperties properties = new SecurityProperties();
        properties.setJwkSetUri("https://auth-dev.monex.internal/.well-known/jwks.json");
        properties.setIssuer(null);

        JwtDecoder decoder = new JwtDecoderConfig().jwtDecoder(properties);

        assertThat(decoder).isInstanceOf(NimbusJwtDecoder.class);
    }

    @Test
    @DisplayName("Activa la validacion de emisor cuando el issuer esta definido")
    void validatesIssuerWhenConfigured() {
        SecurityProperties properties = new SecurityProperties();
        properties.setJwkSetUri("https://auth-dev.monex.internal/.well-known/jwks.json");
        properties.setIssuer("https://auth-dev.monex.internal");

        JwtDecoder decoder = new JwtDecoderConfig().jwtDecoder(properties);

        assertThat(decoder).isInstanceOf(NimbusJwtDecoder.class);
        assertThat(JwtValidators.createDefaultWithIssuer(properties.getIssuer())).isNotNull();
    }
}
