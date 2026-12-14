package com.monex.auth.registry;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Entidad minima del catalogo de aplicaciones (specs/architecture 10.1).
 *
 * <p>
 * El esquema lo crea Flyway, nunca Hibernate ({@code ddl-auto=validate}). Solo guarda la <em>referencia</em> al secreto
 * de OpenShift, nunca su valor (RNF-001).
 */
@Entity
@Table(name = "registry_application")
public class ApplicationEntity {

    @Id
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "application_id", nullable = false, length = 64, unique = true)
    private String applicationId;

    @Column(name = "display_name", nullable = false, length = 128)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(name = "authentication_channel", nullable = false, length = 16)
    private AuthenticationChannelType authenticationChannel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private ApplicationStatus status;

    @Column(name = "client_id", nullable = false, length = 128)
    private String clientId;

    @Column(name = "credential_secret_ref", nullable = false, length = 256)
    private String credentialSecretRef;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "redirect_uris", nullable = false, columnDefinition = "text[]")
    private List<String> redirectUris;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "allowed_audiences", nullable = false, columnDefinition = "text[]")
    private List<String> allowedAudiences;

    @Column(name = "token_ttl_seconds", nullable = false)
    private Integer tokenTtlSeconds;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by", nullable = false, length = 128)
    private String createdBy;

    @Column(name = "updated_by", nullable = false, length = 128)
    private String updatedBy;

    @Version
    @Column(name = "version", nullable = false)
    private Integer version;

    protected ApplicationEntity() {
        // Requerido por JPA.
    }

    public ApplicationEntity(String applicationId, String displayName, AuthenticationChannelType authenticationChannel,
            ApplicationStatus status, String clientId, String credentialSecretRef, List<String> redirectUris,
            List<String> allowedAudiences, Integer tokenTtlSeconds, Instant createdAt, String operator) {
        this.applicationId = applicationId;
        this.displayName = displayName;
        this.authenticationChannel = authenticationChannel;
        this.status = status;
        this.clientId = clientId;
        this.credentialSecretRef = credentialSecretRef;
        this.redirectUris = redirectUris == null ? List.of() : List.copyOf(redirectUris);
        this.allowedAudiences = allowedAudiences == null ? List.of() : List.copyOf(allowedAudiences);
        this.tokenTtlSeconds = tokenTtlSeconds;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
        this.createdBy = operator;
        this.updatedBy = operator;
        this.version = 1;
    }

    public Long getId() {
        return id;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public AuthenticationChannelType getAuthenticationChannel() {
        return authenticationChannel;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public String getClientId() {
        return clientId;
    }

    public String getCredentialSecretRef() {
        return credentialSecretRef;
    }

    public List<String> getRedirectUris() {
        return redirectUris == null ? List.of() : redirectUris;
    }

    public List<String> getAllowedAudiences() {
        return allowedAudiences == null ? List.of() : allowedAudiences;
    }

    public Integer getTokenTtlSeconds() {
        return tokenTtlSeconds;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public Integer getVersion() {
        return version;
    }

    /** Canal de autenticacion persistido (specs/architecture 10.1). */
    public enum AuthenticationChannelType {
        ENTRA_ID,
        WSO2
    }
}
