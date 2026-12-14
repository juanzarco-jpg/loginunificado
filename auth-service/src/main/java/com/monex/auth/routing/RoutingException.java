package com.monex.auth.routing;

/**
 * Excepcion de enrutamiento con codigo de error estable (specs/architecture 7).
 *
 * <p>
 * La mapea el manejador global de excepciones; nunca se construye la respuesta en el controlador.
 */
public class RoutingException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final RoutingError error;

    public RoutingException(RoutingError error, String message) {
        super(message);
        this.error = error;
    }

    public RoutingError getError() {
        return error;
    }

    /** Catalogo de errores de enrutamiento (CB-01, CB-02, CB-06, CB-10). */
    public enum RoutingError {
        APPLICATION_ID_REQUIRED,
        APPLICATION_NOT_REGISTERED,
        APPLICATION_INACTIVE,
        INVALID_REDIRECT_URI,
        CONFIGURATION_ERROR,
        CLIENT_AUTH_FAILED
    }
}
