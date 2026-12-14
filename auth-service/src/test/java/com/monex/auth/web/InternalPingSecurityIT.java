package com.monex.auth.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.monex.auth.common.context.RequestContextProvider;
import com.monex.auth.common.security.RequestContextFilter;
import com.monex.auth.config.SecurityConfig;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Pruebas de la cadena de seguridad (AC-05, SCN-006).
 *
 * <p>
 * Verifican que la ruta interna protegida responde 401 sin token y 200 con un token valido, y que la correlacion se
 * propaga en la respuesta.
 */
@WebMvcTest(controllers = InternalPingController.class)
@Import({SecurityConfig.class, RequestContextFilter.class, RequestContextProvider.class})
class InternalPingSecurityIT {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    @DisplayName("La ruta interna protegida responde 401 sin token")
    void protectedRouteRejectsAnonymousRequest() throws Exception {
        mockMvc.perform(get("/api/v1/internal/ping")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("La ruta interna protegida responde 200 con token valido")
    void protectedRouteAcceptsValidToken() throws Exception {
        mockMvc.perform(get("/api/v1/internal/ping").with(jwt().jwt(jwt -> jwt.issuer("https://auth-dev.monex.internal")
                .subject("usuario-dev").claim("scope", "auth:internal")))).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("La respuesta propaga el X-Correlation-Id recibido")
    void propagatesCorrelationId() throws Exception {
        mockMvc.perform(get("/api/v1/internal/ping").header("X-Correlation-Id", "corr-test-001").with(jwt()))
                .andExpect(status().isOk()).andExpect(header().string("X-Correlation-Id", "corr-test-001"));
    }

    @Test
    @DisplayName("Genera un X-Correlation-Id cuando la solicitud no lo trae")
    void generatesCorrelationIdWhenAbsent() throws Exception {
        mockMvc.perform(get("/api/v1/internal/ping").with(jwt())).andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-Id"));
    }
}
