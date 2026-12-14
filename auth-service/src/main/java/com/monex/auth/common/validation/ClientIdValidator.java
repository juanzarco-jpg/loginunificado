package com.monex.auth.common.validation;

/**
 * Validador compartido del {@code client_id} (specs/modules 3.2).
 *
 * <p>
 * No vacio, longitud maxima de 128 caracteres y sin espacios.
 */
public final class ClientIdValidator {

    /** Longitud maxima admitida para el client id. */
    public static final int MAX_LENGTH = 128;

    private ClientIdValidator() {
    }

    public static boolean isValid(String clientId) {
        if (clientId == null || clientId.isBlank()) {
            return false;
        }
        String value = clientId.trim();
        return value.length() <= MAX_LENGTH && value.chars().noneMatch(Character::isWhitespace);
    }
}
