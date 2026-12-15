package com.monex.auth.web;

import com.monex.auth.common.context.RequestContext;
import com.monex.auth.common.context.RequestContextProvider;
import com.monex.auth.common.validation.ApplicationIdValidator;

import jakarta.validation.Valid;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint de andamiaje del login (US-003).
 *
 * <p>
 * Ejercita el contrato HTTP de la fachada (ruta, JSON de entrada y salida, sobre de error, correlacion) antes de que
 * exista la autenticacion real: no consulta el catalogo de aplicaciones, ni los adaptadores de proveedores, ni el
 * emisor de credenciales, ni el registro de auditoria (AC-03), y no emite token, claims ni jti (AC-02). Vive bajo
 * {@code /api/v1/stub/**} porque no pertenece al contrato publico de specs/architecture 15.2, reservado al login real
 * por application_id (F1/F3); el endpoint se retira cuando ese login exista.
 *
 * <p>
 * Se registra solo cuando {@code monex.stub.login.enabled=true} (perfil dev): con la bandera deshabilitada el
 * controlador no existe y la ruta responde 404 real, nunca una respuesta simulada (AC-05).
 */
@RestController
@RequestMapping("/api/v1/stub")
@ConditionalOnProperty(prefix = "monex.stub.login", name = "enabled", havingValue = "true")
public class StubLoginController {

    /** Estado simulado que comunica que la autenticacion real sigue en construccion. */
    public static final String STATUS_STUB_IN_CONSTRUCTION = "STUB_IN_CONSTRUCTION";

    private static final String STUB_MESSAGE = "Autenticacion real no implementada en este corte: "
            + "respuesta simulada para probar el contrato HTTP.";

    private final RequestContextProvider requestContextProvider;

    public StubLoginController(RequestContextProvider requestContextProvider) {
        this.requestContextProvider = requestContextProvider;
    }

    /**
     * Valida la entrada y compone la respuesta simulada del contrato HTTP.
     *
     * @param request
     *            cuerpo con id y app ya validados por Bean Validation
     * @return respuesta 200 con el estado simulado; los errores de validacion los atiende GlobalExceptionHandler con el
     *         sobre comun de specs/architecture 15.5
     */
    @PostMapping("/login")
    public ResponseEntity<StubLoginResponse> login(@Valid @RequestBody StubLoginRequest request) {
        String correlationId = requestContextProvider.current().map(RequestContext::correlationId).orElse("unknown");
        String applicationId = Optional.ofNullable(ApplicationIdValidator.normalize(request.app()).orElse(null))
                .orElseGet(() -> request.app().trim().toLowerCase(Locale.ROOT));

        StubLoginResponse response = new StubLoginResponse(STATUS_STUB_IN_CONSTRUCTION, false, STUB_MESSAGE,
                new StubLoginResponse.Received(request.id(), request.app()), applicationId, correlationId,
                Instant.now());
        return ResponseEntity.ok(response);
    }
}
