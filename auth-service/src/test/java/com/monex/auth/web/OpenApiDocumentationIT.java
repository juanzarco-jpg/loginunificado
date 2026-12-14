package com.monex.auth.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.monex.auth.common.security.RequestContextFilter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Pruebas de la documentacion OpenAPI 3 habilitada (US-002, AC-01..AC-04; SCN-001, SCN-003, SCN-004).
 *
 * <p>
 * Con el perfil {@code dev} y springdoc habilitado, verifica contra el contexto completo que {@code /v3/api-docs} sirve
 * un documento OpenAPI 3.x y Swagger UI responde, que la correlacion se conserva, y que el {@code permitAll} de las
 * rutas de documentacion no debilita la ruta interna protegida ni las reglas de actuator. Patrón
 * {@code ObservabilityEndpointsIT}: aplicacion completa con PostgreSQL real (Testcontainers) y secretos de prueba.
 *
 * <p>
 * Requiere Docker. En un entorno sin Docker se ejecutan en CI con {@code ./mvnw clean verify}.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class OpenApiDocumentationIT {

    private static final Pattern OPENAPI_VERSION = Pattern.compile("\"openapi\"\\s*:\\s*\"([^\"]+)\"");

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

    @org.springframework.boot.test.web.server.LocalServerPort
    private int port;

    @Test
    @DisplayName("Con la bandera habilitada, /v3/api-docs responde 200 con un documento OpenAPI 3.x")
    void apiDocsServesOpenApiThreeDocument() {
        ResponseEntity<String> response = restTemplate.getForEntity("/v3/api-docs", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Matcher matcher = OPENAPI_VERSION.matcher(response.getBody());
        assertThat(matcher.find()).as("el cuerpo declara el campo openapi").isTrue();
        assertThat(matcher.group(1)).startsWith("3.");
    }

    @Test
    @DisplayName("Con la bandera habilitada, /v3/api-docs incluye la cabecera X-Correlation-Id")
    void apiDocsResponseCarriesCorrelationId() {
        ResponseEntity<String> response = restTemplate.getForEntity("/v3/api-docs", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getFirst(RequestContextFilter.CORRELATION_ID_HEADER)).isNotBlank();
    }

    @Test
    @DisplayName("Swagger UI index responde 200")
    void swaggerUiIndexResponds200() {
        ResponseEntity<String> response = restTemplate.getForEntity("/swagger-ui/index.html", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_TYPE)).contains("text/html");
    }

    @Test
    @DisplayName("/swagger-ui.html redirige a /swagger-ui/index.html")
    void swaggerUiHtmlRedirectsToIndex() throws IOException {
        HttpURLConnection connection = (HttpURLConnection) URI.create("http://localhost:" + port + "/swagger-ui.html")
                .toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        int status = connection.getResponseCode();

        assertThat(HttpStatus.valueOf(status).is3xxRedirection()).as("estado %s", status).isTrue();
        assertThat(connection.getHeaderField("Location")).contains("/swagger-ui/index.html");
    }

    @Test
    @DisplayName("La ruta interna protegida sigue respondiendo 401 sin token")
    void internalPingWithoutTokenIsUnauthorized() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/internal/ping", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("Actuator health sigue publico y UP")
    void actuatorHealthRemainsPublicAndUp() {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/health", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("\"status\":\"UP\"");
    }

    private static Path createSecretsRoot() {
        try {
            Path root = Files.createTempDirectory("monex-secrets-docs-test");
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
