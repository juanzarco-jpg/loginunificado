package com.monex.auth.routing;

import static org.assertj.core.api.Assertions.assertThat;

import com.monex.auth.common.dto.AuthenticationChannel;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de los contratos del proveedor de identidad (specs/modules 4.1).
 *
 * <p>
 * Los records anidados son parte del contrato entre M1, M2 y M3; se cubren aqui porque la implementacion real de los
 * adaptadores llega en F3.
 */
class IdentityProviderContractsTest {

    @Test
    @DisplayName("AuthenticationRequest expone los parametros de inicio")
    void authenticationRequestExposesParameters() {
        IdentityProvider.AuthenticationRequest request = new IdentityProvider.AuthenticationRequest("banca-personas",
                "https://banca.monex.internal/auth/callback", List.of("openid"), "state-1", "nonce-1",
                "usuario@monex.internal");

        assertThat(request.applicationId()).isEqualTo("banca-personas");
        assertThat(request.redirectUri()).contains("callback");
        assertThat(request.scopes()).containsExactly("openid");
        assertThat(request.state()).isEqualTo("state-1");
        assertThat(request.nonce()).isEqualTo("nonce-1");
        assertThat(request.loginHint()).isEqualTo("usuario@monex.internal");
    }

    @Test
    @DisplayName("AuthenticationChallenge distingue redireccion de formulario")
    void authenticationChallengeDistinguishesKind() {
        Instant expiresAt = Instant.now().plusSeconds(120);
        IdentityProvider.AuthenticationChallenge redirect = new IdentityProvider.AuthenticationChallenge(
                IdentityProvider.AuthenticationChallenge.Kind.REDIRECT,
                "https://login.microsoftonline.com/authorize?state=state-1", null, Map.of(), expiresAt);
        IdentityProvider.AuthenticationChallenge form = new IdentityProvider.AuthenticationChallenge(
                IdentityProvider.AuthenticationChallenge.Kind.FORM, null, "/auth/wso2/login", Map.of("username", ""),
                expiresAt);

        assertThat(redirect.kind()).isEqualTo(IdentityProvider.AuthenticationChallenge.Kind.REDIRECT);
        assertThat(redirect.redirectUrl()).isNotNull();
        assertThat(form.kind()).isEqualTo(IdentityProvider.AuthenticationChallenge.Kind.FORM);
        assertThat(form.formAction()).isEqualTo("/auth/wso2/login");
        assertThat(IdentityProvider.AuthenticationChallenge.Kind.NONE).isNotNull();
    }

    @Test
    @DisplayName("AuthenticationCallback transporta la respuesta cruda del IdP")
    void authenticationCallbackCarriesRawResponse() {
        IdentityProvider.AuthenticationCallback callback = new IdentityProvider.AuthenticationCallback("auth-code-1",
                "state-1", "id-token-1", "saml-assertion-1", null, null);

        assertThat(callback.code()).isEqualTo("auth-code-1");
        assertThat(callback.idToken()).isEqualTo("id-token-1");
        assertThat(callback.samlResponse()).isEqualTo("saml-assertion-1");
        assertThat(callback.error()).isNull();
    }

    @Test
    @DisplayName("Credentials transporta las credenciales del flujo WSO2")
    void credentialsCarryWso2Flow() {
        IdentityProvider.Credentials credentials = new IdentityProvider.Credentials("usuario-1", "secreto");

        assertThat(credentials.username()).isEqualTo("usuario-1");
        assertThat(credentials.password()).isEqualTo("secreto");
    }

    @Test
    @DisplayName("Los dos canales de autenticacion estan declarados")
    void bothChannelsAreDeclared() {
        assertThat(AuthenticationChannel.values()).containsExactly(AuthenticationChannel.ENTRA_ID,
                AuthenticationChannel.WSO2);
    }
}
