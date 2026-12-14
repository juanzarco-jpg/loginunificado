package com.monex.auth.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propiedades tipadas de Microsoft Entra ID (specs/modules 3.3).
 *
 * <p>
 * Los valores sensibles nunca se versionan: solo la referencia al secreto de OpenShift.
 */
@Validated
@ConfigurationProperties(prefix = "monex.entra")
public class EntraIdProperties {

    @NotBlank
    private String tenant;

    @NotBlank
    private String clientId;

    @NotBlank
    private String issuer;

    @NotBlank
    private String jwkSetUri;

    @NotBlank
    private String authorizationEndpoint;

    @NotBlank
    private String tokenEndpoint;

    /** Nombre del Secret de OpenShift con el client secret. */
    private String clientSecretRef;

    /** Ruta del archivo montado con el client secret. */
    private String clientSecretFile;

    public String getTenant() {
        return tenant;
    }

    public void setTenant(String tenant) {
        this.tenant = tenant;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getJwkSetUri() {
        return jwkSetUri;
    }

    public void setJwkSetUri(String jwkSetUri) {
        this.jwkSetUri = jwkSetUri;
    }

    public String getAuthorizationEndpoint() {
        return authorizationEndpoint;
    }

    public void setAuthorizationEndpoint(String authorizationEndpoint) {
        this.authorizationEndpoint = authorizationEndpoint;
    }

    public String getTokenEndpoint() {
        return tokenEndpoint;
    }

    public void setTokenEndpoint(String tokenEndpoint) {
        this.tokenEndpoint = tokenEndpoint;
    }

    public String getClientSecretRef() {
        return clientSecretRef;
    }

    public void setClientSecretRef(String clientSecretRef) {
        this.clientSecretRef = clientSecretRef;
    }

    public String getClientSecretFile() {
        return clientSecretFile;
    }

    public void setClientSecretFile(String clientSecretFile) {
        this.clientSecretFile = clientSecretFile;
    }
}
