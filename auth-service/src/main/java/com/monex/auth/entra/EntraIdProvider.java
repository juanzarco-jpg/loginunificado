package com.monex.auth.entra;

import com.monex.auth.common.context.RequestContext;
import com.monex.auth.common.dto.AuthenticationChannel;
import com.monex.auth.routing.IdentityProvider;
import com.monex.auth.token.model.CanonicalClaims;

/**
 * Marcador del adaptador de identidad interna (M2, F3).
 *
 * <p>
 * En F0 la plantilla solo delimita la frontera: la implementacion del flujo OIDC nativo con MFA de Microsoft se
 * desarrolla en F3 (specs/modules 5). Ninguna clase de este paquete se referencia desde fuera de el (specs/architecture
 * 3.2).
 */
public final class EntraIdProvider implements IdentityProvider {

    @Override
    public AuthenticationChannel channel() {
        return AuthenticationChannel.ENTRA_ID;
    }

    @Override
    public AuthenticationChallenge initiate(AuthenticationRequest request, RequestContext context) {
        throw new UnsupportedOperationException("El flujo OIDC de Entra ID se implementa en F3 (M2).");
    }

    @Override
    public CanonicalClaims complete(AuthenticationCallback callback, RequestContext context) {
        throw new UnsupportedOperationException("El flujo OIDC de Entra ID se implementa en F3 (M2).");
    }

    @Override
    public CanonicalClaims authenticate(Credentials credentials, RequestContext context) {
        throw new UnsupportedOperationException("Entra ID no admite autenticacion directa por credenciales.");
    }
}
