package com.monex.auth.wso2;

import com.monex.auth.common.context.RequestContext;
import com.monex.auth.common.dto.AuthenticationChannel;
import com.monex.auth.routing.IdentityProvider;
import com.monex.auth.token.model.CanonicalClaims;

/**
 * Marcador del adaptador de identidad externa (M3, F3).
 *
 * <p>
 * En F0 la plantilla solo delimita la frontera: la implementacion de SAML 2.0, Client Credentials, PKCS12 y OIDC contra
 * WSO2 por el enlace privado Axtel se desarrolla en F3 (specs/modules 5). Ninguna clase de este paquete se referencia
 * desde fuera de el (specs/architecture 3.2).
 */
public final class Wso2Provider implements IdentityProvider {

    @Override
    public AuthenticationChannel channel() {
        return AuthenticationChannel.WSO2;
    }

    @Override
    public AuthenticationChallenge initiate(AuthenticationRequest request, RequestContext context) {
        throw new UnsupportedOperationException("El flujo WSO2 se implementa en F3 (M3).");
    }

    @Override
    public CanonicalClaims complete(AuthenticationCallback callback, RequestContext context) {
        throw new UnsupportedOperationException("El flujo WSO2 se implementa en F3 (M3).");
    }

    @Override
    public CanonicalClaims authenticate(Credentials credentials, RequestContext context) {
        throw new UnsupportedOperationException("El flujo WSO2 se implementa en F3 (M3).");
    }
}
