package com.monex.auth.routing;

import com.monex.auth.common.context.RequestContext;
import com.monex.auth.common.dto.AuthenticationChannel;
import com.monex.auth.token.model.CanonicalClaims;

import java.util.List;
import java.util.Map;

/**
 * Abstraccion interna del proveedor de identidad (specs/modules 4.1).
 *
 * <p>
 * La declara M1 y la implementan M2 ({@code entra-id-auth}) y M3 ({@code wso2-auth}). Ninguna clase de {@code entra/} o
 * {@code wso2/} se referencia fuera de su propio modulo (specs/architecture 3.2).
 */
public interface IdentityProvider {

    /**
     * Canal que implementa este proveedor.
     *
     * @return canal de autenticacion
     */
    AuthenticationChannel channel();

    /**
     * Inicia el flujo de autenticacion.
     *
     * @param request
     *            parametros de la solicitud
     * @param context
     *            contexto de correlación
     * @return reto al cliente: redireccion (Entra ID) o formulario (WSO2)
     */
    AuthenticationChallenge initiate(AuthenticationRequest request, RequestContext context);

    /**
     * Consume la respuesta del IdP y devuelve los claims canonicos.
     *
     * @param callback
     *            respuesta cruda del IdP
     * @param context
     *            contexto de correlación
     * @return claims canonicos normalizados
     */
    CanonicalClaims complete(AuthenticationCallback callback, RequestContext context);

    /**
     * Autenticacion directa con credenciales (flujo WSO2 / microfront).
     *
     * @param credentials
     *            credenciales capturadas por el microfront
     * @param context
     *            contexto de correlación
     * @return claims canonicos normalizados
     */
    CanonicalClaims authenticate(Credentials credentials, RequestContext context);

    /**
     * Parametros de inicio de autenticacion.
     *
     * @param applicationId
     *            aplicacion cliente
     * @param redirectUri
     *            URI de retorno autorizada
     * @param scopes
     *            ambitos solicitados
     * @param state
     *            valor anti-falsificacion (obligatorio en el flujo Entra ID)
     * @param nonce
     *            valor anti-repeticion (obligatorio en el flujo Entra ID)
     * @param loginHint
     *            identidad sugerida
     */
    record AuthenticationRequest(String applicationId, String redirectUri, List<String> scopes, String state,
            String nonce, String loginHint) {
    }

    /**
     * Reto al cliente.
     *
     * @param kind
     *            naturaleza del reto
     * @param redirectUrl
     *            URL de redireccion (Entra ID)
     * @param formAction
     *            URL de envio del formulario (WSO2)
     * @param fields
     *            campos del formulario
     * @param expiresAt
     *            caducidad del reto
     */
    record AuthenticationChallenge(Kind kind, String redirectUrl, String formAction, Map<String, String> fields,
            java.time.Instant expiresAt) {

        /** Naturaleza del reto devuelto al cliente. */
        public enum Kind {
            REDIRECT,
            FORM,
            NONE
        }
    }

    /**
     * Respuesta cruda del IdP.
     *
     * @param code
     *            codigo de autorizacion
     * @param state
     *            valor anti-falsificacion devuelto
     * @param idToken
     *            id_token del IdP
     * @param samlResponse
     *            assertion SAML
     * @param error
     *            codigo de error del IdP
     * @param errorDescription
     *            descripcion del error del IdP
     */
    record AuthenticationCallback(String code, String state, String idToken, String samlResponse, String error,
            String errorDescription) {
    }

    /**
     * Credenciales de usuario. Solo para el flujo WSO2: nunca se persisten ni se registran (RNF-001).
     *
     * @param username
     *            usuario
     * @param password
     *            contrasena
     */
    record Credentials(String username, String password) {
    }
}
