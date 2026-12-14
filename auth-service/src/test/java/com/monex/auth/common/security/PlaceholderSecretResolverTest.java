package com.monex.auth.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.monex.auth.config.SecretsProperties;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pruebas del mecanismo de resolucion de secretos (RNF-001, DEC-004).
 *
 * <p>
 * El valor de un secreto se resuelve en runtime desde un archivo montado o una variable de entorno; nunca se lee de
 * properties planas.
 */
class PlaceholderSecretResolverTest {

    @Test
    @DisplayName("Resuelve un secreto desde un archivo montado")
    void resolvesFromMountedFile(@TempDir Path tempDir) throws IOException {
        Path secretFile = tempDir.resolve("token-signing-key");
        Files.writeString(secretFile, "contenido-secreto", StandardCharsets.UTF_8);
        SecretsProperties properties = propertiesWithRoot(tempDir);
        PlaceholderSecretResolver resolver = new PlaceholderSecretResolver(properties);

        assertThat(resolver.resolve(secretFile.toString())).contains("contenido-secreto");
    }

    @Test
    @DisplayName("Resuelve un secreto por nombre contra la raiz de secretos montados")
    void resolvesByNameFromMountRoot(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("registry-password"), "clave", StandardCharsets.UTF_8);
        PlaceholderSecretResolver resolver = new PlaceholderSecretResolver(propertiesWithRoot(tempDir));

        assertThat(resolver.resolve("registry-password")).contains("clave");
    }

    @Test
    @DisplayName("Devuelve vacio cuando el secreto no existe (nunca un valor por defecto)")
    void returnsEmptyWhenSecretIsMissing(@TempDir Path tempDir) {
        PlaceholderSecretResolver resolver = new PlaceholderSecretResolver(propertiesWithRoot(tempDir));

        assertThat(resolver.resolve("inexistente")).isEmpty();
        assertThat(resolver.resolve(null)).isEmpty();
        assertThat(resolver.resolve("  ")).isEmpty();
    }

    @Test
    @DisplayName("require aborta con mensaje explicito cuando el secreto falta")
    void requireFailsFast(@TempDir Path tempDir) {
        PlaceholderSecretResolver resolver = new PlaceholderSecretResolver(propertiesWithRoot(tempDir));

        assertThatThrownBy(() -> resolver.require("inexistente", "clave de firma"))
                .isInstanceOf(PlaceholderSecretResolver.MissingSecretException.class)
                .hasMessageContaining("clave de firma").hasMessageContaining("inexistente");
    }

    private SecretsProperties propertiesWithRoot(Path root) {
        SecretsProperties properties = new SecretsProperties();
        properties.setMountRoot(root.toString());
        return properties;
    }
}
