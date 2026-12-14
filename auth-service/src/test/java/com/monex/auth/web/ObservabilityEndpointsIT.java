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
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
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
 * Pruebas de observabilidad del servicio (AC-11, SCN-013).
 *
 * <p>
 * Verifican contra el contexto completo de la aplicacion que los endpoints de salud, informacion y metricas responden
 * con el formato esperado. Los endpoints de actuator no existen en un slice {@code WebMvcTest}, por lo que estas
 * pruebas levantan la aplicacion completa con PostgreSQL real (Testcontainers) y los secretos obligatorios de prueba.
 *
 * <p>
 * Requiere Docker. En un entorno sin Docker se ejecutan en CI con {@code ./mvnw clean verify}.
 */
@Testcontainers
@AutoConfigureObservability
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
// Spring Boot desactiva la observabilidad en las pruebas (DisableObservabilityContextCustomizer fija
// management.defaults.metrics.export.enabled=false), por lo que el endpoint /actuator/prometheus no se
// registra y el scrape responde 404. @AutoConfigureObservability lo reactiva para poder verificarlo.

@ActiveProfiles("dev")
class ObservabilityEndpointsIT {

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
    @DisplayName("El endpoint de salud responde 200 con el estado UP")
    void healthEndpointReportsUp() {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/health", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("\"status\":\"UP\"");
    }

    @Test
    @DisplayName("El endpoint de informacion responde 200")
    void infoEndpointResponds() {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/info", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @DisplayName("El endpoint de metricas expone metricas de la plataforma")
    void metricsEndpointExposesMetrics() {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/prometheus", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("jvm");
    }

    @Test
    @DisplayName("Los grupos de sonda readiness y liveness responden 200 con estado UP")
    void probeGroupsReportUp() {
        ResponseEntity<String> readiness = restTemplate.getForEntity("/actuator/health/readiness", String.class);
        ResponseEntity<String> liveness = restTemplate.getForEntity("/actuator/health/liveness", String.class);

        assertThat(readiness.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(readiness.getBody()).contains("\"status\":\"UP\"");
        assertThat(liveness.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(liveness.getBody()).contains("\"status\":\"UP\"");
    }

    private static Path createSecretsRoot() {
        try {
            Path root = Files.createTempDirectory("monex-secrets-test");
            Files.writeString(root.resolve("registry-password"), "clave-de-prueba", StandardCharsets.UTF_8);
            Files.writeString(root.resolve("token-signing-key"), "clave-de-firma-de-prueba", StandardCharsets.UTF_8);
            // El perfil dev declara sus secretos obligatorios con el sufijo del ambiente
            // (monex.secrets.required): sin estos archivos el arranque aborta por fail-fast.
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
