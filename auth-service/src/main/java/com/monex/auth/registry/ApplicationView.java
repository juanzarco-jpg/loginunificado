package com.monex.auth.registry;

import com.monex.auth.common.dto.AuthenticationChannel;

import java.time.Duration;
import java.util.List;
import java.util.Set;

/**
 * Vista de una aplicacion del catalogo (specs/modules 4.4).
 *
 * <p>
 * Nunca expone el valor de un secreto: solo la referencia al secreto de OpenShift.
 */
public record ApplicationView(String applicationId, String displayName, AuthenticationChannel channel,
        ApplicationStatus status, String clientId, String credentialSecretRef, List<String> redirectUris,
        Set<String> allowedAudiences, Duration tokenTtl, int version) {

    public ApplicationView {
        redirectUris = redirectUris == null ? List.of() : List.copyOf(redirectUris);
        allowedAudiences = allowedAudiences == null ? Set.of() : Set.copyOf(allowedAudiences);
    }
}
