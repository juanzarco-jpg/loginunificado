package com.monex.auth.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.monex.auth.common.context.RequestContext;
import com.monex.auth.common.context.RequestContextProvider;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Pruebas del filtro de correlacion (specs/modules 3.4.4).
 */
class RequestContextFilterTest {

    private final RequestContextFilter filter = new RequestContextFilter();

    @Test
    @DisplayName("Propaga el X-Correlation-Id recibido y publica el contexto")
    void propagatesIncomingCorrelationId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/internal/ping");
        request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "corr-77");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER)).isEqualTo("corr-77");
        Object attribute = request.getAttribute(RequestContextProvider.ATTRIBUTE);
        assertThat(attribute).isInstanceOf(RequestContext.class);
        assertThat(((RequestContext) attribute).correlationId()).isEqualTo("corr-77");
    }

    @Test
    @DisplayName("Genera un correlation id cuando la solicitud no lo trae")
    void generatesCorrelationIdWhenAbsent() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/internal/ping");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        String correlationId = response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER);
        assertThat(correlationId).isNotBlank();
        assertThat(correlationId.length()).isGreaterThanOrEqualTo(32);
    }

    @Test
    @DisplayName("Deriva la IP del cliente de X-Forwarded-For cuando existe")
    void derivesClientIpFromForwardedHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/internal/ping");
        request.addHeader("X-Forwarded-For", "203.0.113.9, 10.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        RequestContext context = (RequestContext) request.getAttribute(RequestContextProvider.ATTRIBUTE);
        assertThat(context).isNotNull();
        assertThat(context.clientIp()).isEqualTo("203.0.113.9");
    }
}
