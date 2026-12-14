package com.monex.auth.token.model;

import com.monex.auth.common.dto.AuthenticationChannel;

import java.util.Set;

/**
 * Claims canonicos normalizados de un sujeto autenticado (specs/modules 3.1).
 *
 * <p>
 * Logica pura (specs/architecture 3.1): sin anotaciones de persistencia, sin red y sin dependencias del framework web.
 *
 * @param subject
 *            identificador del sujeto
 * @param displayName
 *            nombre visible
 * @param email
 *            correo corporativo
 * @param upn
 *            nombre de usuario principal
 * @param roles
 *            roles del sujeto
 * @param amr
 *            metodos de autenticacion aplicados (mfa cuando aplica)
 * @param channel
 *            canal por el que se autentico el sujeto
 * @param applicationId
 *            aplicacion a la que se emite el token
 */
public record CanonicalClaims(String subject, String displayName, String email, String upn, Set<String> roles,
        Set<String> amr, AuthenticationChannel channel, String applicationId) {

    public CanonicalClaims {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
        amr = amr == null ? Set.of() : Set.copyOf(amr);
    }

    /**
     * Indica si el sujeto se autentico con MFA (claim {@code amr} con el valor {@code mfa}).
     *
     * @return {@code true} si el canal de autenticacion reflejo MFA
     */
    public boolean multiFactorAuthenticated() {
        return amr.contains("mfa");
    }
}
