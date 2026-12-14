package com.monex.auth.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propiedades de la cadena de seguridad del resource server (specs/architecture 17).
 *
 * <p>
 * El JWKS publicado por Monex permite a las aplicaciones cliente verificar los tokens emitidos.
 */
@Validated
@ConfigurationProperties(prefix = "monex.security")
public class SecurityProperties {

    /** URI del JWKS propio con la clave publica de verificacion de tokens. */
    @NotBlank
    private String jwkSetUri;

    /** Emisor esperado en el token; si se deja vacio no se valida {@code iss}. */
    private String issuer;

    /** Tolerancia de reloj, en segundos, al validar {@code exp}/{@code nbf}. */
    private long clockSkewSeconds = 60;

    public String getJwkSetUri() {
        return jwkSetUri;
    }

    public void setJwkSetUri(String jwkSetUri) {
        this.jwkSetUri = jwkSetUri;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public long getClockSkewSeconds() {
        return clockSkewSeconds;
    }

    public void setClockSkewSeconds(long clockSkewSeconds) {
        this.clockSkewSeconds = clockSkewSeconds;
    }
}
