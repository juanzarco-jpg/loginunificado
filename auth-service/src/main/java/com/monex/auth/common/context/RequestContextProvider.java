package com.monex.auth.common.context;

import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * Acceso al {@link RequestContext} de la solicitud en curso.
 *
 * <p>
 * El contexto lo deposita el filtro de correlación; esta clase es el punto único de lectura para que las capas
 * superiores no dependan del framework web.
 */
@Component
public class RequestContextProvider {

    /** Atributo bajo el que el filtro de correlación publica el contexto. */
    public static final String ATTRIBUTE = RequestContext.class.getName();

    public Optional<RequestContext> current() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return Optional.empty();
        }
        Object value = attributes.getAttribute(ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        return value instanceof RequestContext context ? Optional.of(context) : Optional.empty();
    }

    public RequestContext required() {
        return current().orElseThrow(() -> new IllegalStateException("No hay RequestContext en la solicitud en curso"));
    }
}
