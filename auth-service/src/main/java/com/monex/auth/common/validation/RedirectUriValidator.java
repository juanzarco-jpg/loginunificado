package com.monex.auth.common.validation;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

/**
 * Validador compartido de la URI de retorno (specs/modules 3.2).
 *
 * <p>
 * Reglas: URI absoluta, esquema {@code https} (o {@code http} solo en DEV), host en la allowlist del ambiente, sin
 * fragmento ni comodin.
 */
public final class RedirectUriValidator {

    private final Set<String> allowedHosts;
    private final boolean allowHttp;

    /**
     * @param allowedHosts
     *            hosts autorizados del ambiente
     * @param allowHttp
     *            {@code true} solo para DEV
     */
    public RedirectUriValidator(Set<String> allowedHosts, boolean allowHttp) {
        this.allowedHosts = Set.copyOf(allowedHosts);
        this.allowHttp = allowHttp;
    }

    /**
     * Valida la URI de retorno.
     *
     * @param raw
     *            valor recibido
     * @return {@code true} si la URI es valida para el ambiente
     */
    public boolean isValid(String raw) {
        if (raw == null || raw.isBlank() || raw.contains("*")) {
            return false;
        }
        URI uri = parse(raw);
        if (uri == null || !uri.isAbsolute() || uri.getHost() == null || uri.getFragment() != null) {
            return false;
        }
        return isSchemeAllowed(uri.getScheme()) && isHostAllowed(uri.getHost());
    }

    private URI parse(String raw) {
        try {
            return new URI(raw);
        } catch (URISyntaxException exception) {
            return null;
        }
    }

    private boolean isSchemeAllowed(String scheme) {
        if (scheme == null) {
            return false;
        }
        String value = scheme.toLowerCase(Locale.ROOT);
        return "https".equals(value) || (allowHttp && "http".equals(value));
    }

    private boolean isHostAllowed(String host) {
        return allowedHosts.contains(host.toLowerCase(Locale.ROOT));
    }
}
