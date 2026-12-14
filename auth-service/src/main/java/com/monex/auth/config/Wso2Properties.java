package com.monex.auth.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propiedades tipadas de WSO2 on-premise, accesible solo por el enlace privado Axtel (specs/modules 3.3).
 *
 * <p>
 * Los timeouts acotan el gasto del presupuesto de latencia de la fachada (RNF-006, CB-07).
 */
@Validated
@ConfigurationProperties(prefix = "monex.wso2")
public class Wso2Properties {

    @NotBlank
    private String host;

    @NotBlank
    private String samlEntityId;

    @NotBlank
    private String samlIdpSsoUrl;

    private String oidcAuthorizationEndpoint;

    private String oidcTokenEndpoint;

    /** Usuario de servicio de Axtel. */
    private String serviceUser;

    /** Nombre del Secret de OpenShift con la credencial del usuario de servicio. */
    private String serviceUserSecretRef;

    /** Ruta del archivo montado con la credencial del usuario de servicio. */
    private String serviceUserSecretFile;

    /** Timeout de conexion en milisegundos. */
    @Min(100)
    private int connectTimeoutMs = 1000;

    /** Timeout de lectura en milisegundos. */
    @Min(100)
    private int readTimeoutMs = 3000;

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public String getSamlEntityId() {
        return samlEntityId;
    }

    public void setSamlEntityId(String samlEntityId) {
        this.samlEntityId = samlEntityId;
    }

    public String getSamlIdpSsoUrl() {
        return samlIdpSsoUrl;
    }

    public void setSamlIdpSsoUrl(String samlIdpSsoUrl) {
        this.samlIdpSsoUrl = samlIdpSsoUrl;
    }

    public String getOidcAuthorizationEndpoint() {
        return oidcAuthorizationEndpoint;
    }

    public void setOidcAuthorizationEndpoint(String oidcAuthorizationEndpoint) {
        this.oidcAuthorizationEndpoint = oidcAuthorizationEndpoint;
    }

    public String getOidcTokenEndpoint() {
        return oidcTokenEndpoint;
    }

    public void setOidcTokenEndpoint(String oidcTokenEndpoint) {
        this.oidcTokenEndpoint = oidcTokenEndpoint;
    }

    public String getServiceUser() {
        return serviceUser;
    }

    public void setServiceUser(String serviceUser) {
        this.serviceUser = serviceUser;
    }

    public String getServiceUserSecretRef() {
        return serviceUserSecretRef;
    }

    public void setServiceUserSecretRef(String serviceUserSecretRef) {
        this.serviceUserSecretRef = serviceUserSecretRef;
    }

    public String getServiceUserSecretFile() {
        return serviceUserSecretFile;
    }

    public void setServiceUserSecretFile(String serviceUserSecretFile) {
        this.serviceUserSecretFile = serviceUserSecretFile;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public int getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public void setReadTimeoutMs(int readTimeoutMs) {
        this.readTimeoutMs = readTimeoutMs;
    }
}
