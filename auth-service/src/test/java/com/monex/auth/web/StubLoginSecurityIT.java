package com.monex.auth.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Pruebas de la cadena de seguridad para el stub de login (US-003, AC-04; SCN-004).
 *
 * <p>
 * Verifican que la ruta stub responde sin credencial ({@code permitAll} antes de {@code anyRequest().authenticated()}),
 * que propaga el {@code X-Correlation-Id} recibido y que las reglas previas no se relajan: la ruta interna sigue
 * rechazando solicitudes sin token; el caso con JWT valido lo cubre InternalPingSecurityIT con su propio controlador.
 */
@WebMvcTest(controllers = StubLoginController.class, properties = "monex.stub.login.enabled=true")
@Import({SecurityConfig.class, RequestContextFilter.class, RequestContextProvider.class})
class StubLoginSecurityIT {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    @DisplayName("La ruta stub responde 200 sin token (permitAll)")
    void stubRouteIsInvocableWithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/stub/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":\"req-001\",\"app\":\"banca-personas\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("STUB_IN_CONSTRUCTION"))
                .andExpect(jsonPath("$.authenticated").value(false));
    }

    @Test
    @DisplayName("La respuesta del stub propaga el X-Correlation-Id recibido")
    void stubRoutePropagatesCorrelationId() throws Exception {
        mockMvc.perform(post("/api/v1/stub/login").contentType(MediaType.APPLICATION_JSON)
                .header("X-Correlation-Id", "corr-stub-sec-001")
                .content("{\"id\":\"req-002\",\"app\":\"banca-personas\"}")).andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-Id", "corr-stub-sec-001"));
    }

    @Test
    @DisplayName("Con cuerpo invalido responde 400 con el sobre comun y VALIDATION_ERROR")
    void invalidBodyRespondsWithCommonEnvelope() throws Exception {
        mockMvc.perform(post("/api/v1/stub/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.correlationId").exists());
    }

    @Test
    @DisplayName("El permitAll del stub no relaja la ruta interna protegida")
    void internalRouteRemainsProtected() throws Exception {
        mockMvc.perform(get("/api/v1/internal/ping")).andExpect(status().isUnauthorized());

    }
}
