package com.monex.auth.common.validation;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Validador compartido de la referencia a un secreto de OpenShift (specs/modules 3.2).
 *
 * <p>
 * Una referencia nunca contiene el valor del secreto: solo el nombre del Secret o la ruta del archivo montado.
 */
public final class SecretRefValidator {

    /** Nombre de un Secret de OpenShift: guiones bajos y guiones, sin espacios. */
    private static final Pattern SECRET_NAME = Pattern.compile("^[a-z0-9][a-z0-9._-]{0,252}$");

    private SecretRefValidator() {
    }

    /**
     * Valida un nombre de Secret referenciado.
     *
     * @param secretRef
     *            nombre del Secret
     * @return {@code true} si el nombre es valido
     */
    public static boolean isValidSecretName(String secretRef) {
        return secretRef != null && SECRET_NAME.matcher(secretRef.trim()).matches();
    }

    /**
     * Valida una referencia en cualquiera de sus dos formas (nombre de Secret o ruta montada).
     *
     * @param secretRef
     *            referencia
     * @return {@code true} si la referencia es utilizable
     */
    public static Optional<String> validate(String secretRef) {
        if (secretRef == null || secretRef.isBlank()) {
            return Optional.empty();
        }
        String value = secretRef.trim();
        if (isValidSecretName(value)) {
            return Optional.of(value);
        }
        if (value.startsWith("/") && value.length() > 1 && !value.contains(" ")) {
            return Optional.of(value);
        }
        return Optional.empty();
    }
}
