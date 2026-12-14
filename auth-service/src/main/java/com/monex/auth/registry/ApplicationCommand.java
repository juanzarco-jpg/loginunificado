package com.monex.auth.registry;

import com.monex.auth.common.dto.AuthenticationChannel;

import java.time.Duration;
import java.util.List;
import java.util.Set;

/**
 * Comando de alta o actualizacion de una aplicacion (specs/modules 4.4).
 *
 * <p>
 * La credencial se referencia, nunca se envia en claro: {@code credentialSecretRef}.
 */
public record ApplicationCommand(String applicationId, String displayName, AuthenticationChannel channel,
        String clientId, String credentialSecretRef, List<String> redirectUris, Set<String> allowedAudiences,
        Duration tokenTtl) {

    public ApplicationCommand {
        redirectUris = redirectUris == null ? List.of() : List.copyOf(redirectUris);
        allowedAudiences = allowedAudiences == null ? Set.of() : Set.copyOf(allowedAudiences);
    }
}
