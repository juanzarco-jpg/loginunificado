package com.monex.auth.token.model;

import java.time.Instant;

/**
 * Resultado de la verificacion de un token (specs/modules 3.1).
 *
 * @param active
 *            indica si el token es valido
 * @param claims
 *            claims verificados, nulos si el token no es valido
 * @param expiresAt
 *            instante de caducidad declarado por el token
 * @param errorCode
 *            codigo de error estable cuando el token no es valido
 */
public record TokenIntrospection(boolean active, CanonicalClaims claims, Instant expiresAt, String errorCode) {

    public static TokenIntrospection valid(CanonicalClaims claims, Instant expiresAt) {
        return new TokenIntrospection(true, claims, expiresAt, null);
    }

    public static TokenIntrospection invalid(String errorCode) {
        return new TokenIntrospection(false, null, null, errorCode);
    }
}
