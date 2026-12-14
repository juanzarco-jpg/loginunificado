package com.monex.auth.registry;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManagerFactory;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Prueba de integracion del esquema y del modelo de persistencia (AC-10, SCN-007).
 *
 * <p>
 * Verifica contra PostgreSQL real (Testcontainers) que:
 * <ul>
 * <li>Flyway crea los esquemas {@code registry} y {@code audit} y las tres tablas;</li>
 * <li>el modelo JPA valida contra el esquema creado por la migracion ({@code ddl-auto=validate});</li>
 * <li>la fila de ejemplo existe y solo guarda la <em>referencia</em> al secreto, nunca su valor.</li>
 * </ul>
 *
 * <p>
 * Requiere Docker. En un entorno sin Docker se ejecuta {@code ./mvnw -Pskip-it clean verify}.
 */
@Testcontainers
@SpringBootTest
@ActiveProfiles("dev")
class RegistrySchemaIT {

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
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private JdbcClient jdbcClient;

    @Test
    @DisplayName("Flyway crea los esquemas registry y audit con las tres tablas del catalogo")
    void flywayCreatesSchemasAndTables() {
        Integer schemas = jdbcClient
                .sql("SELECT count(*) FROM information_schema.schemata " + "WHERE schema_name IN ('registry', 'audit')")
                .query(Integer.class).single();
        Integer registryTables = jdbcClient.sql(
                "SELECT count(*) FROM information_schema.tables " + "WHERE table_schema = 'registry' AND table_name IN "
                        + "('registry_application', 'registry_application_history')")
                .query(Integer.class).single();
        Integer auditTables = jdbcClient.sql("SELECT count(*) FROM information_schema.tables "
                + "WHERE table_schema = 'audit' AND table_name = 'audit_event'").query(Integer.class).single();

        assertThat(schemas).isEqualTo(2);
        assertThat(registryTables).isEqualTo(2);
        assertThat(auditTables).isEqualTo(1);
    }

    @Test
    @DisplayName("El modelo JPA valida contra el esquema creado por la migracion")
    void jpaModelValidatesAgainstMigratedSchema() {
        assertThat(entityManagerFactory.getMetamodel().getEntities()).hasSize(1);
        assertThat(entityManagerFactory.getMetamodel().getEntities())
                .allSatisfy(entity -> assertThat(entity.getJavaType()).isEqualTo(ApplicationEntity.class));
    }

    @Test
    @DisplayName("La fila de ejemplo existe y solo contiene la referencia al secreto")
    void seedRowExistsWithoutSecretValues() {
        String secretRef = jdbcClient.sql("SELECT credential_secret_ref FROM registry.registry_application "
                + "WHERE application_id = 'banca-personas'").query(String.class).single();

        assertThat(secretRef).isEqualTo("banca-personas-credential-dev");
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
