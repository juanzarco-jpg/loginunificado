package com.monex.auth.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propiedades tipadas de la clave de firma de tokens (specs/modules 3.3).
 *
 * <p>
 * El algoritmo se fija por configuracion y nunca por la cabecera del token (specs/architecture 12.4).
 */
@Validated
@ConfigurationProperties(prefix = "monex.token.signing")
public class TokenSigningProperties {

    @NotBlank
    @Pattern(regexp = "RS256|RS384|RS512", message = "algoritmo de firma no soportado")
    private String algorithm = "RS256";

    /** Identificador de la clave, publicado en la cabecera del token. */
    @NotBlank
    private String keyId;

    /** Emisor de los tokens emitidos. */
    @NotBlank
    private String issuer;

    /** Nombre del Secret de OpenShift con la clave privada. */
    private String privateKeySecretRef;

    /** Ruta del archivo montado con la clave privada. */
    private String privateKeyFile;

    /** Vigencia por defecto del token en segundos. */
    private int defaultTtlSeconds = 900;

    public String getAlgorithm() {
        return algorithm;
    }

    public void setAlgorithm(String algorithm) {
        this.algorithm = algorithm;
    }

    public String getKeyId() {
        return keyId;
    }

    public void setKeyId(String keyId) {
        this.keyId = keyId;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getPrivateKeySecretRef() {
        return privateKeySecretRef;
    }

    public void setPrivateKeySecretRef(String privateKeySecretRef) {
        this.privateKeySecretRef = privateKeySecretRef;
    }

    public String getPrivateKeyFile() {
        return privateKeyFile;
    }

    public void setPrivateKeyFile(String privateKeyFile) {
        this.privateKeyFile = privateKeyFile;
    }

    public int getDefaultTtlSeconds() {
        return defaultTtlSeconds;
    }

    public void setDefaultTtlSeconds(int defaultTtlSeconds) {
        this.defaultTtlSeconds = defaultTtlSeconds;
    }
}
