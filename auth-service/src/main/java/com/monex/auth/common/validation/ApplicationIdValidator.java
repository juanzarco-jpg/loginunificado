package com.monex.auth.common.validation;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Validador compartido del {@code application_id} (specs/modules 3.2).
 *
 * <p>
 * Una sola implementacion, usada por M1, M6 y M7: los validadores no se duplican por modulo.
 */
public final class ApplicationIdValidator {

    /** Formato canonico del identificador de aplicacion. */
    public static final Pattern FORMAT = Pattern.compile("^[a-z0-9][a-z0-9-]{2,63}$");

    private ApplicationIdValidator() {
    }

    /**
     * Normaliza a minusculas y valida el formato.
     *
     * @param raw
     *            valor recibido
     * @return identificador normalizado, o vacio si el valor es nulo o no cumple el formato
     */
    public static Optional<String> normalize(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String normalized = raw.trim().toLowerCase(java.util.Locale.ROOT);
        if (!FORMAT.matcher(normalized).matches()) {
            return Optional.empty();
        }
        return Optional.of(normalized);
    }

    public static boolean isValid(String raw) {
        return normalize(raw).isPresent();
    }
}
