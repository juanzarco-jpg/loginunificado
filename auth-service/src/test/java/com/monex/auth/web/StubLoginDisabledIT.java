package com.monex.auth.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
 * Pruebas del stub de login deshabilitado (US-003, AC-05; SCN-005).
 *
 * <p>
 * Estado simetrico de {@code StubLoginEndpointIT}: con {@code monex.stub.login.enabled=false} forzada por properties
 * (el estado que heredan qa y prod de la configuracion base), el controlador no se registra y la ruta responde 404
 * real; nunca una respuesta simulada. Demuestra tambien que el {@code permitAll} de {@code SecurityConfig} no crea
 * rutas inexistentes y que la ruta interna sigue protegida.
 *
 * <p>
 * Requiere Docker. En un entorno sin Docker se ejecutan en CI con {@code ./mvnw clean verify}.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "monex.stub.login.enabled=false"})
@ActiveProfiles("dev")
class StubLoginDisabledIT {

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
    @DisplayName("Con la bandera deshabilitada, POST /api/v1/stub/login responde 404 real")
    void stubRouteRespondsReal404WhenDisabled() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = restTemplate.postForEntity("/api/v1/stub/login",
                new HttpEntity<>("{\"id\":\"req-001\",\"app\":\"banca-personas\"}", headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        if (response.getBody() != null) {
            assertThat((String) JsonPath.read(response.getBody(), "$.error")).isNotEqualTo("VALIDATION_ERROR");
        }
    }

    @Test
    @DisplayName("La ruta interna protegida sigue respondiendo 401 sin token")
    void internalPingRemainsUnauthorized() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/internal/ping", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private static Path createSecretsRoot() {
        try {
            Path root = Files.createTempDirectory("monex-secrets-stub-disabled-test");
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
