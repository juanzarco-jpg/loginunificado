package com.monex.auth.token;

import com.monex.auth.common.dto.AuthenticationChannel;
import com.monex.auth.routing.RoutingRule;
import com.monex.auth.token.model.CanonicalClaims;
import com.monex.auth.token.model.IssuedToken;
import com.monex.auth.token.model.TokenIntrospection;

import java.util.Map;

/**
 * Contrato del servicio de tokens (specs/modules 4.2).
 *
 * <p>
 * Lo declara M4 y lo consume M1. La normalizacion de claims vive aqui, no en los adaptadores de proveedor
 * (specs/modules 2).
 */
public interface TokenService {

    /**
     * Emite un JWT normalizado para la aplicacion.
     *
     * @param claims
     *            claims canonicos
     * @param applicationId
     *            aplicacion destinataria
     * @param rule
     *            regla de enrutamiento con audiencia y TTL
     * @return token emitido con su metadato
     */
    IssuedToken issue(CanonicalClaims claims, String applicationId, RoutingRule rule);

    /**
     * Verifica criptograficamente un token emitido.
     *
     * @param token
     *            token serializado
     * @param applicationId
     *            aplicacion que presenta el token
     * @return resultado de la introspeccion
     */
    TokenIntrospection verify(String token, String applicationId);

    /**
     * Normaliza los claims crudos de un IdP al modelo canonico.
     *
     * @param raw
     *            claims del IdP
     * @param channel
     *            canal de autenticacion
     * @return claims canonicos
     */
    CanonicalClaims normalize(Map<String, Object> raw, AuthenticationChannel channel);
}
