package com.monex.auth.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Pruebas del contrato HTTP del stub de login habilitado (US-003, AC-01, AC-02; SCN-001, SCN-002).
 *
 * <p>
 * Con el perfil {@code dev} (stub habilitado), verifica contra el contexto completo que {@code POST /api/v1/stub/login}
 * responde 200 con el JSON simulado (valores recibidos, applicationId normalizado, estado STUB_IN_CONSTRUCTION,
 * authenticated=false, correlacion y marca de tiempo), que no emite token/claims/jti, y que la entrada invalida cae al
 * sobre comun de error con VALIDATION_ERROR y HTTP 400. Patrón {@code OpenApiDocumentationIT}: aplicacion completa con
 * PostgreSQL real (Testcontainers) y secretos de prueba.
 *
 * <p>
 * Requiere Docker. En un entorno sin Docker se ejecutan en CI con {@code ./mvnw clean verify}.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class StubLoginEndpointIT {

    private static final Path SECRETS_ROOT = createSecretsRoot();

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("monex_auth").withUsername("auth_service").withPassword("clave-de-prueba");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("monex.registry.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("monex.registry.datasource.username", POSTGRES::getUsername);
        registry.add("monex.registry.datasource.password-secret-ref", () -> "registry-password");
        registry.add("monex.secrets.mount-root", () -> SECRETS_ROOT.toString());
        registry.add("spring.flyway.locations", () -> "filesystem:../database");
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    @DisplayName("Con entrada valida responde 200 con el JSON simulado del contrato")
    void validRequestResponds200WithStubContract() {
        ResponseEntity<String> response = post("{\"id\":\"req-001\",\"app\":\"Banca-Personas\"}", "corr-stub-001");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getFirst("X-Correlation-Id")).isEqualTo("corr-stub-001");

        String body = response.getBody();
        assertThat(JsonPath.<String>read(body, "$.status")).isEqualTo("STUB_IN_CONSTRUCTION");
        assertThat(JsonPath.<Boolean>read(body, "$.authenticated")).isFalse();
        assertThat(JsonPath.<String>read(body, "$.message")).isNotBlank();
        assertThat(JsonPath.<String>read(body, "$.received.id")).isEqualTo("req-001");
        assertThat(JsonPath.<String>read(body, "$.received.app")).isEqualTo("Banca-Personas");
        assertThat(JsonPath.<String>read(body, "$.applicationId")).isEqualTo("banca-personas");
        assertThat(JsonPath.<String>read(body, "$.correlationId")).isEqualTo("corr-stub-001");
        assertThat(Instant.parse((String) JsonPath.read(body, "$.timestamp"))).isNotNull();
    }

    @Test
    @DisplayName("La respuesta no emite token, claims ni jti")
    void responseDoesNotEmitsTokenMaterial() {
        ResponseEntity<String> response = post("{\"id\":\"req-002\",\"app\":\"banca-personas\"}", "corr-stub-002");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).doesNotContain("\"token\"", "\"access_token\"", "\"claims\"", "\"jti\"");
    }

    @Test
    @DisplayName("Con id vacio responde 400 con el sobre comun y VALIDATION_ERROR")
    void blankIdResponds400WithCommonErrorEnvelope() {
        ResponseEntity<String> response = post("{\"id\":\"\",\"app\":\"banca-personas\"}", "corr-stub-400a");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertCommonEnvelope(response.getBody(), "corr-stub-400a");
    }

    @Test
    @DisplayName("Con app fuera del formato canonico responde 400 con el sobre comun")
    void invalidAppFormatResponds400WithCommonErrorEnvelope() {
        ResponseEntity<String> response = post("{\"id\":\"req-003\",\"app\":\"Banca Personas!\"}", "corr-stub-400b");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertCommonEnvelope(response.getBody(), "corr-stub-400b");
    }

    @Test
    @DisplayName("Con id mayor a 64 caracteres responde 400 con el sobre comun")
    void oversizedIdResponds400WithCommonErrorEnvelope() {
        String oversizedId = "x".repeat(65);
        ResponseEntity<String> response = post("{\"id\":\"" + oversizedId + "\",\"app\":\"banca-personas\"}",
                "corr-stub-400c");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertCommonEnvelope(response.getBody(), "corr-stub-400c");
    }

    private ResponseEntity<String> post(String jsonBody, String correlationId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Correlation-Id", correlationId);
        return restTemplate.postForEntity("/api/v1/stub/login", new HttpEntity<>(jsonBody, headers), String.class);
    }

    private void assertCommonEnvelope(String body, String expectedCorrelationId) {
        assertThat(JsonPath.<String>read(body, "$.error")).isEqualTo("VALIDATION_ERROR");
        assertThat(JsonPath.<String>read(body, "$.errorDescription")).isNotBlank();
        assertThat(JsonPath.<String>read(body, "$.correlationId")).isEqualTo(expectedCorrelationId);
        Instant.parse((String) JsonPath.read(body, "$.timestamp"));
    }

    private static Path createSecretsRoot() {
        try {
            Path root = Files.createTempDirectory("monex-secrets-stub-test");
            Files.writeString(root.resolve("registry-password"), "clave-de-prueba", StandardCharsets.UTF_8);
            Files.writeString(root.resolve("token-signing-key"), "clave-de-firma-de-prueba", StandardCharsets.UTF_8);
            Files.writeString(root.resolve("registry-password-dev"), "clave-de-prueba", StandardCharsets.UTF_8);
            Files.writeString(root.resolve("token-signing-key-dev"), "clave-de-firma-de-prueba",
                    StandardCharsets.UTF_8);
            root.toFile().deleteOnExit();
            return root;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
