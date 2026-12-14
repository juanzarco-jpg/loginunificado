package com.monex.auth.web;

import static org.assertj.core.api.Assertions.assertThat;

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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Pruebas de la documentacion OpenAPI 3 deshabilitada (US-002, AC-02; SCN-002).
 *
 * <p>
 * Estado simetrico de {@code OpenApiDocumentationIT}: con properties que fuerzan
 * {@code monex.docs.swagger-ui.enabled=false}, {@code springdoc.api-docs.enabled=false} y
 * {@code springdoc.swagger-ui.enabled=false} (el estado que heredan qa y prod de la base), las rutas de documentacion
 * no exponen contenido y responden 404. Demuestra tambien que el {@code permitAll} de {@code SecurityConfig} no crea
 * rutas inexistentes. Patrón {@code ObservabilityEndpointsIT}: aplicacion completa con PostgreSQL real (Testcontainers)
 * y secretos de prueba.
 *
 * <p>
 * Requiere Docker. En un entorno sin Docker se ejecutan en CI con {@code ./mvnw clean verify}.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "monex.docs.swagger-ui.enabled=false", "springdoc.api-docs.enabled=false",
        "springdoc.swagger-ui.enabled=false"})
@ActiveProfiles("dev")
class OpenApiDocumentationDisabledIT {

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
    @DisplayName("Con las claves deshabilitadas, /v3/api-docs responde 404")
    void apiDocsResponds404WhenDisabled() {
        ResponseEntity<String> response = restTemplate.getForEntity("/v3/api-docs", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Con las claves deshabilitadas, /swagger-ui/index.html responde 404")
    void swaggerUiResponds404WhenDisabled() {
        ResponseEntity<String> response = restTemplate.getForEntity("/swagger-ui/index.html", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    private static Path createSecretsRoot() {
        try {
            Path root = Files.createTempDirectory("monex-secrets-docs-disabled-test");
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
