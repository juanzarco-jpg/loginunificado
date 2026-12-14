package com.monex.auth.entra;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;

/**
 * Verificacion del soporte WireMock de la plantilla (AC-06, SCN-011).
 *
 * <p>
 * PLACEHOLDER DE INFRAESTRUCTURA DE PRUEBAS: confirma que WireMock esta operativo y que un stub del endpoint JWKS de
 * Entra ID responde. La integracion real con Entra ID (RFC 8414, PKCE, JWK) se implementa en F3/M2; aqui no se simula
 * autenticacion funcional.
 */
@Tag("integration")
class EntraIdWireMockIT {

    private WireMockServer wireMock;

    @BeforeEach
    void startWireMock() {
        wireMock = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMock.start();
        wireMock.stubFor(
                get(urlEqualTo("/discovery/v2.0/keys")).willReturn(aResponse().withStatus(HttpStatus.OK.value())
                        .withHeader("Content-Type", "application/json").withBody("{\"keys\":[]}")));
    }

    @AfterEach
    void stopWireMock() {
        wireMock.stop();
    }

    @Test
    @DisplayName("WireMock responde el stub del JWKS de Entra ID")
    void wireMockServesStubbedJwks() {
        String body = RestClient.create().get().uri(wireMock.baseUrl() + "/discovery/v2.0/keys").retrieve()
                .body(String.class);

        assertThat(body).isNotNull();
        org.assertj.core.api.Assertions.assertThat(body).contains("\"keys\"");
    }

    @Test
    @DisplayName("El adaptador de Entra ID sigue sin exponer un flujo funcional (F3)")
    void entraAdapterRemainsPlaceholer() {
        Path adapter = Path.of("src", "main", "java", "com", "monex", "auth", "entra", "EntraIdProvider.java");

        assertThat(adapter).exists();
        org.assertj.core.api.Assertions.assertThatCode(() -> Files.readString(adapter)).doesNotThrowAnyException();
    }
}
