package com.monex.auth.common.validation;

import java.util.Collection;

/**
 * Validador compartido de las audiencias del token normalizado (specs/modules 3.2).
 *
 * <p>
 * Cada audiencia admitida es una URI o un URN; la lista nunca puede estar vacia.
 */
public final class AudienceValidator {

    private AudienceValidator() {
    }

    /**
     * Valida el conjunto de audiencias.
     *
     * @param audiences
     *            audiencias configuradas
     * @return {@code true} si la lista no esta vacia y todas las entradas tienen formato valido
     */
    public static boolean isValid(Collection<String> audiences) {
        if (audiences == null || audiences.isEmpty()) {
            return false;
        }
        return audiences.stream().allMatch(AudienceValidator::isValidAudience);
    }

    /**
     * Valida una audiencia individual.
     *
     * @param audience
     *            audiencia a validar
     * @return {@code true} si tiene formato de URN o URI
     */
    public static boolean isValidAudience(String audience) {
        if (audience == null || audience.isBlank()) {
            return false;
        }
        String value = audience.trim();
        if (value.startsWith("urn:")) {
            return value.length() > 4;
        }
        return value.contains("://") && !value.contains(" ");
    }
}
