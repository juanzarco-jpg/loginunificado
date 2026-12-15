package com.monex.auth.web;

import java.time.Instant;

/**
 * Respuesta del stub de login (US-003, AC-02).
 *
 * <p>
 * No construye el sobre de tokens del contrato publico (specs/architecture 15.4): no hay identidad autenticada, por lo
 * que no se emiten token, claims ni jti, ni se simula sesion.
 *
 * @param status
 *            estado simulado que comunica que la autenticacion real sigue en construccion
 * @param authenticated
 *            siempre false: no hay sesion ni identidad autenticada
 * @param message
 *            aclaracion explicita de que la autenticacion real no esta implementada en este corte
 * @param received
 *            valores recibidos en la solicitud, devueltos para el diagnostico del contrato
 * @param applicationId
 *            identificador de aplicacion normalizado con ApplicationIdValidator
 * @param correlationId
 *            identificador de correlacion de la solicitud
 * @param timestamp
 *            instante de composicion de la respuesta
 */
public record StubLoginResponse(String status, boolean authenticated, String message, Received received,
        String applicationId, String correlationId, Instant timestamp) {

    /**
     * Valores recibidos en la solicitud.
     *
     * @param id
     *            valor recibido en el campo id
     * @param app
     *            valor recibido en el campo app
     */
    public record Received(String id, String app) {
    }
}
