package com.monex.auth.common.security;

import com.monex.auth.common.context.RequestContext;
import com.monex.auth.common.context.RequestContextProvider;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filtro que genera y propaga el identificador de correlacion (specs/modules 3.4.4).
 *
 * <p>
 * Lee la cabecera {@code X-Correlation-Id}; si no viene, genera un UUID. La respuesta siempre lo devuelve para que el
 * consumidor pueda trazar la llamada.
 */
@Component("monexRequestContextFilter")
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestContextFilter extends OncePerRequestFilter {

    /** Cabecera de correlación del contrato de API (specs/architecture 15.1). */
    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    private static final Logger log = LoggerFactory.getLogger(RequestContextFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String correlationId = resolveCorrelationId(request);
        RequestContext context = new RequestContext(applicationId(request), correlationId, Instant.now(),
                clientIp(request));
        request.setAttribute(RequestContextProvider.ATTRIBUTE, context);
        response.setHeader(CORRELATION_ID_HEADER, correlationId);
        log.debug("request_in corr={} path={}", correlationId, request.getRequestURI());
        filterChain.doFilter(request, response);
    }

    private String resolveCorrelationId(HttpServletRequest request) {
        String header = request.getHeader(CORRELATION_ID_HEADER);
        if (header != null && !header.isBlank()) {
            return header.trim();
        }
        return UUID.randomUUID().toString();
    }

    private String applicationId(HttpServletRequest request) {
        String header = request.getHeader("X-Application-Id");
        return header == null || header.isBlank() ? null : header.trim();
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
