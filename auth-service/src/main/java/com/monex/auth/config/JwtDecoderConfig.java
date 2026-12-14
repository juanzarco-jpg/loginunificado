package com.monex.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Decoder JWT del resource server (RF-003).
 *
 * <p>
 * El JWKS esta parametrizado por ambiente; la validacion del emisor se activa cuando {@code monex.security.issuer} esta
 * definido. La verificacion criptografica completa de los tokens emitidos (RS256 con clave propia de Monex) corresponde
 * al token-service de M4.
 */
@Configuration
public class JwtDecoderConfig {

    @Bean
    public JwtDecoder jwtDecoder(SecurityProperties securityProperties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(securityProperties.getJwkSetUri()).build();
        if (securityProperties.getIssuer() != null && !securityProperties.getIssuer().isBlank()) {
            decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(securityProperties.getIssuer()));
        }
        return decoder;
    }
}
