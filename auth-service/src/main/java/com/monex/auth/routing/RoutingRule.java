package com.monex.auth.routing;

import com.monex.auth.common.dto.AuthenticationChannel;

import java.time.Duration;
import java.util.List;
import java.util.Set;

/**
 * Regla de enrutamiento de una aplicacion (specs/modules 3.1).
 *
 * <p>
 * Logica pura: sin anotaciones de persistencia, sin red y sin dependencias del framework web.
 *
 * @param applicationId
 *            identificador de la aplicacion cliente
 * @param channel
 *            canal de autenticacion
 * @param redirectUris
 *            allowlist de URIs de retorno
 * @param allowedAudiences
 *            audiencias validas del token normalizado
 * @param tokenTtl
 *            vigencia del token emitido
 * @param active
 *            estado de la aplicacion en el catalogo
 */
public record RoutingRule(String applicationId, AuthenticationChannel channel, List<String> redirectUris,
        Set<String> allowedAudiences, Duration tokenTtl, boolean active) {

    public RoutingRule {
        redirectUris = redirectUris == null ? List.of() : List.copyOf(redirectUris);
        allowedAudiences = allowedAudiences == null ? Set.of() : Set.copyOf(allowedAudiences);
    }

    /**
     * Indica si la URI de retorno esta autorizada para la aplicacion.
     *
     * @param redirectUri
     *            URI recibida
     * @return {@code true} si pertenece a la allowlist
     */
    public boolean allowsRedirectUri(String redirectUri) {
        return redirectUri != null && redirectUris.contains(redirectUri);
    }
}
