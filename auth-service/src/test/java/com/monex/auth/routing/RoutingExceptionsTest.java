package com.monex.auth.routing;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de las excepciones de enrutamiento (CB-01, CB-02, CB-06, CB-10).
 */
class RoutingExceptionsTest {

    @Test
    @DisplayName("RoutingException expone su codigo de error estable")
    void exposesRoutingError() {
        RoutingException exception = new RoutingException(RoutingException.RoutingError.APPLICATION_INACTIVE,
                "La aplicacion esta inactiva.");

        assertThat(exception.getError()).isEqualTo(RoutingException.RoutingError.APPLICATION_INACTIVE);
        assertThat(exception.getMessage()).contains("inactiva");
    }

    @Test
    @DisplayName("IdentityProviderException distingue errores reintentables")
    void distinguishesRetryableProviderErrors() {
        IdentityProviderException timeout = new IdentityProviderException("WSO2_TIMEOUT", true, 503,
                "El enlace privado Axtel no respondio a tiempo.");
        IdentityProviderException badCredentials = new IdentityProviderException("WSO2_INVALID_CREDENTIALS", false, 401,
                "Las credenciales no son validas.");

        assertThat(timeout.isRetryable()).isTrue();
        assertThat(badCredentials.isRetryable()).isFalse();
        assertThat(badCredentials.getProviderErrorCode()).isEqualTo("WSO2_INVALID_CREDENTIALS");
    }
}
