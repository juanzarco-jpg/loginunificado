package com.monex.auth.common.validation;

import java.time.Duration;

/**
 * Validador compartido del TTL del token emitido (specs/modules 3.2).
 *
 * <p>
 * Rango admitido: 60 s a 3600 s.
 */
public final class TokenTtlValidator {

    /** TTL minimo admitido, en segundos. */
    public static final long MIN_SECONDS = 60L;

    /** TTL maximo admitido, en segundos. */
    public static final long MAX_SECONDS = 3600L;

    private TokenTtlValidator() {
    }

    public static boolean isValid(Duration ttl) {
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            return false;
        }
        long seconds = ttl.getSeconds();
        return seconds >= MIN_SECONDS && seconds <= MAX_SECONDS;
    }
}
