package com.monex.auth.token.model;

import java.time.Instant;

/**
 * Resultado de la emision de un token normalizado (specs/modules 3.1).
 *
 * @param token
 *            JWT serializado
 * @param expiresAt
 *            instante de caducidad
 * @param jti
 *            identificador unico del token (UUID v4) para trazabilidad y revocacion
 */
public record IssuedToken(String token, Instant expiresAt, String jti) {
}
