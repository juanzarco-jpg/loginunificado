package com.monex.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.FileSystemResource;

/**
 * Test de seguridad del repositorio (AC-08, AC-12, SCN-008).
 *
 * <p>
 * Verifica que ningun archivo versionado contiene un valor de secreto, una contrasena, una clave privada o una URI con
 * credencial embebida (RNF-001, DEC-004).
 */
class NoSecretsInRepositoryTest {

    private static final List<String> EXCLUDED_DIRECTORIES = List.of(".git", "target", "node_modules", ".idea",
            ".vscode", ".devspace", "skill", ".agent");
    private static final List<String> ANALYSED_SUFFIXES = List.of(".yml", ".yaml", ".properties", ".xml", ".java",
            ".sql", ".json", ".sh", ".env");
    private static final List<String> PROFILES = List.of("dev", "qa", "prod");

    @Test
    @DisplayName("Ningun archivo versionado contiene contrasenas ni valores de secreto")
    void noHardcodedSecrets() throws IOException {
        List<String> offenders = new ArrayList<>();
        forEachAnalysableFile((relativePath, content) -> content.lines().map(String::trim).filter(
                line -> !line.isEmpty() && !line.startsWith("#") && !line.startsWith("//") && !line.startsWith("*"))
                .forEach(line -> {
                    String lower = line.toLowerCase(Locale.ROOT);
                    if (isSecretAssignment(lower, "password:", "password-secret-ref", "password-file",
                            "passwordsecretref")) {
                        offenders.add(relativePath + " -> password assignment");
                    }
                    if (isSecretAssignment(lower, "private_key:", "private-key-secret-ref")) {
                        offenders.add(relativePath + " -> private key assignment");
                    }
                    if (isSecretAssignment(lower, "client_secret:", "client-secret-ref")) {
                        offenders.add(relativePath + " -> client secret assignment");
                    }
                }));
        assertThat(offenders).as("No debe haber valores de secreto en el repositorio").isEmpty();
    }

    @Test
    @DisplayName("Ningun archivo contiene una URI con credencial embebida")
    void noCredentialsInUris() throws IOException {
        List<String> offenders = new ArrayList<>();
        forEachAnalysableFile((relativePath, content) -> content.lines().map(String::trim)
                .filter(line -> line.contains("://") && line.contains("@")).filter(line -> !line.contains("//${"))
                .forEach(line -> offenders.add(relativePath + " -> URI with @")));
        assertThat(offenders).as("Ninguna URI puede llevar credenciales embebidas").isEmpty();
    }

    @Test
    @DisplayName("Ningun archivo versionado es una clave privada ni un almacen de claves")
    void noPrivateKeyMaterial() throws IOException {
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(repositoryRoot())) {
            paths.filter(Files::isRegularFile).filter(path -> {
                String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
                return name.endsWith(".pkcs12") || name.endsWith(".p12") || name.endsWith(".jks")
                        || name.endsWith(".key") || name.endsWith(".pem") || name.endsWith(".p8")
                        || name.endsWith(".keystore");
            }).forEach(path -> offenders.add(path.toString()));
        }
        assertThat(offenders).as("No debe haber material criptografico en el repositorio").isEmpty();
    }

    @Test
    @DisplayName("Los secretos obligatorios se referencian por nombre de Secret, no por valor")
    void requiredSecretsAreReferences() {
        for (String profile : PROFILES) {
            Properties properties = loadProfile("application-" + profile + ".yml");
            for (String name : properties.stringPropertyNames()) {
                if (name.startsWith("monex.secrets.required.")) {
                    assertThat(properties.getProperty(name)).as("referencia del secreto %s en perfil %s", name, profile)
                            .matches("^[a-z0-9][a-z0-9._-]{2,63}$");
                }
            }
        }
    }

    private boolean isSecretAssignment(String line, String key, String... allowedMarkers) {
        int keyIndex = indexOfKeyAtStart(line, key);
        if (keyIndex < 0) {
            return false;
        }
        for (String marker : allowedMarkers) {
            if (line.contains(marker)) {
                return false;
            }
        }
        String value = line.substring(keyIndex + key.length()).trim();
        return !value.isEmpty() && !value.equals("\"\"") && !value.equals("''");
    }

    private int indexOfKeyAtStart(String line, String key) {
        int index = line.indexOf(key);
        while (index >= 0) {
            if (index == 0 || line.charAt(index - 1) == ' ') {
                return index;
            }
            index = line.indexOf(key, index + 1);
        }
        return -1;
    }

    private void forEachAnalysableFile(FileConsumer consumer) {
        try (Stream<Path> paths = Files.walk(repositoryRoot())) {
            List<Path> files = paths.filter(Files::isRegularFile).filter(path -> !isExcluded(path))
                    .filter(path -> ANALYSED_SUFFIXES.contains(extensionOf(path))).toList();
            assertThat(files).as("Debe haber archivos de configuracion que analizar").isNotEmpty();
            for (Path file : files) {
                consumer.accept(repositoryRoot().relativize(file).toString(), read(file));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private Properties loadProfile(String resource) {
        Path file = Path.of("src", "main", "resources").resolve(resource);
        Properties properties = new Properties();
        try {
            for (PropertySource<?> source : new YamlPropertySourceLoader().load(resource,
                    new FileSystemResource(file))) {
                if (source instanceof EnumerablePropertySource<?> enumerable) {
                    for (String name : enumerable.getPropertyNames()) {
                        Object value = enumerable.getProperty(name);
                        if (value != null) {
                            properties.put(name, String.valueOf(value));
                        }
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("No se pudo leer " + resource, exception);
        }
        return properties;
    }

    private Path repositoryRoot() {
        Path module = Path.of("").toAbsolutePath();
        return module.getParent() == null ? module : module.getParent();
    }

    private boolean isExcluded(Path path) {
        for (Path segment : path) {
            if (EXCLUDED_DIRECTORIES.contains(segment.toString().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return path.getFileName().toString().equals("NoSecretsInRepositoryTest.java");
    }

    private String extensionOf(Path path) {
        String name = path.getFileName().toString();
        int index = name.lastIndexOf('.');
        return index < 0 ? "" : name.substring(index);
    }

    private String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return "";
        }
    }

    @FunctionalInterface
    private interface FileConsumer {
        void accept(String relativePath, String content);
    }
}
