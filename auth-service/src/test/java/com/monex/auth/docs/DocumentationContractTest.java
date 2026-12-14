package com.monex.auth.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Contrato documental de la documentacion OpenAPI 3 (US-002, AC-07; SCN-006).
 *
 * <p>
 * Verifica sobre los archivos reales del repositorio que la documentacion entregada por el change es la declarada:
 * {@code docs/configuration-contract.md} documenta el contrato {@code monex.docs.*} con los valores por ambiente, y
 * {@code docs/runbook-local.md} indica el flujo local completo hasta Swagger UI y la nota de 404 en qa/prod. El delta
 * de arquitectura del change registra la dependencia {@code springdoc-openapi-starter-webmvc-ui} 2.6.0 en la tabla 2.1.
 *
 * <p>
 * Patron {@code DeployManifestsTest}: se leen los archivos del repositorio desde la raiz del modulo.
 */
class DocumentationContractTest {

    private static final Path REPOSITORY_ROOT = repositoryRoot();

    private static final Path CONFIGURATION_CONTRACT = REPOSITORY_ROOT.resolve("docs/configuration-contract.md");

    private static final Path RUNBOOK_LOCAL = REPOSITORY_ROOT.resolve("docs/runbook-local.md");

    private static final Path ARCHITECTURE_DELTA = REPOSITORY_ROOT
            .resolve(".devspace/changes/CHG-20261214-001/specs/architecture/spec.md");

    private static Path repositoryRoot() {
        Path module = Path.of("").toAbsolutePath();
        return module.getParent() == null ? module : module.getParent();
    }

    @Test
    @DisplayName("El contrato de configuracion documenta monex.docs y las tres claves de documentacion por ambiente")
    void configurationContractDocumentsDocsKeys() throws IOException {
        String content = read(CONFIGURATION_CONTRACT);

        assertThat(content).as("seccion monex.docs").contains("monex.docs");
        assertThat(content).as("bandera de intencion").contains("monex.docs.swagger-ui.enabled");
        assertThat(content).as("clave api-docs").contains("springdoc.api-docs.enabled");
        assertThat(content).as("clave swagger-ui").contains("springdoc.swagger-ui.enabled");
        assertThat(content).as("herencia segura en qa/prod").contains("qa").contains("prod");
    }

    @Test
    @DisplayName("El runbook local indica el arranque con perfil dev y la URL de Swagger UI")
    void runbookDocumentsLocalSwaggerFlow() throws IOException {
        String content = read(RUNBOOK_LOCAL);

        assertThat(content).as("perfil dev").contains("SPRING_PROFILES_ACTIVE=dev");
        assertThat(content).as("comando de arranque").contains("spring-boot:run");
        assertThat(content).as("URL de Swagger UI").contains("http://localhost:8080/swagger-ui/index.html");
        assertThat(content).as("contrato OpenAPI").contains("/v3/api-docs");
        assertThat(content).as("comportamiento en qa/prod").contains("404");
    }

    @Test
    @DisplayName("El delta de arquitectura registra springdoc 2.6.0 en la tabla 2.1")
    void architectureDeltaRegistersSpringdoc() throws IOException {
        String content = read(ARCHITECTURE_DELTA);

        assertThat(content).as("dependencia registrada").contains("springdoc-openapi-starter-webmvc-ui");
        assertThat(content).as("version fijada").contains("2.6.0");
        assertThat(content).as("seccion 2.1 del delta").contains("2.1");
    }

    private String read(Path file) throws IOException {
        assertThat(file).as("archivo %s", file).exists();
        return Files.readString(file, StandardCharsets.UTF_8);
    }
}
