package com.monex.auth.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test de arquitectura de la plantilla (specs/architecture 3.2).
 *
 * <p>
 * Verifica la regla de imports del monorepo sin dependencias adicionales:
 * <ul>
 * <li>ninguna clase de {@code entra} ni de {@code wso2} se referencia desde fuera de su modulo;</li>
 * <li>{@code common}, {@code token/model} y {@code routing/RoutingRule} no dependen del framework web ni de anotaciones
 * de persistencia;</li>
 * <li>los adaptadores solo dependen de {@code common} y de la interfaz {@code IdentityProvider}.</li>
 * </ul>
 */
class PackageBoundaryArchitectureTest {

    private static final Path SOURCE_ROOT = Path.of("src", "main", "java", "com", "monex", "auth");

    @Test
    @DisplayName("Los adaptadores entra y wso2 no se referencian fuera de su propio modulo")
    void adaptersAreNotReferencedOutsideTheirModule() {
        List<String> offenders = new ArrayList<>();

        forEachJavaFile((relativePath, content) -> {
            String packageName = packageOf(content);
            boolean insideAdapter = packageName.startsWith("com.monex.auth.entra")
                    || packageName.startsWith("com.monex.auth.wso2");
            if (insideAdapter) {
                return;
            }
            if (content.contains("com.monex.auth.entra.") || content.contains("com.monex.auth.wso2.")) {
                offenders.add(relativePath);
            }
        });

        assertThat(offenders).as("Ninguna clase de entra/ o wso2/ puede referenciarse desde fuera de su modulo")
                .isEmpty();
    }

    @Test
    @DisplayName("common/dto, common/validation, token/model y routing/RoutingRule no dependen de web ni de persistencia")
    void purePackagesDoNotDependOnWebOrPersistence() {
        List<String> offenders = new ArrayList<>();

        forEachJavaFile((relativePath, content) -> {
            if (!isPureSource(relativePath)) {
                return;
            }
            if (content.contains("jakarta.persistence") || content.contains("org.springframework.web")
                    || content.contains("org.springframework.stereotype")
                    || content.contains("org.springframework.data")) {
                offenders.add(relativePath);
            }
        });

        assertThat(offenders).as("Los paquetes puros no dependen de web, stereotypes ni persistencia").isEmpty();
    }

    @Test
    @DisplayName("Los adaptadores dependen solo de common, routing y token.model")
    void adaptersDependOnlyOnAllowedPackages() {
        List<String> offenders = new ArrayList<>();

        forEachJavaFile((relativePath, content) -> {
            String packageName = packageOf(content);
            if (!packageName.startsWith("com.monex.auth.entra") && !packageName.startsWith("com.monex.auth.wso2")) {
                return;
            }
            for (String imported : importsOf(content)) {
                if (!imported.startsWith("com.monex.auth.")) {
                    continue;
                }
                boolean allowed = imported.startsWith("com.monex.auth.common")
                        || imported.startsWith("com.monex.auth.routing")
                        || imported.startsWith("com.monex.auth.token.model");
                if (!allowed) {
                    offenders.add(relativePath + " -> " + imported);
                }
            }
        });

        assertThat(offenders).as("Los adaptadores solo dependen de common, routing y token.model").isEmpty();
    }

    @Test
    @DisplayName("El arbol de paquetes M0..M6 esta completo")
    void expectedPackagesExist() {
        for (String expected : List.of("config", "common/dto", "common/error", "common/context", "common/security",
                "common/validation", "routing", "entra", "wso2", "token", "token/model", "audit", "registry", "web")) {
            assertThat(Files.isDirectory(SOURCE_ROOT.resolve(expected))).as("Debe existir el paquete %s", expected)
                    .isTrue();
        }
    }

    private void forEachJavaFile(FileConsumer consumer) {
        try (Stream<Path> paths = Files.walk(SOURCE_ROOT)) {
            List<Path> files = paths.filter(path -> path.toString().endsWith(".java")).toList();
            assertThat(files).as("Debe haber clases de producción que analizar").isNotEmpty();
            for (Path file : files) {
                consumer.accept(SOURCE_ROOT.relativize(file).toString(), read(file));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private String packageOf(String content) {
        return content.lines().filter(line -> line.startsWith("package "))
                .map(line -> line.substring("package ".length()).replace(";", "").trim()).findFirst().orElse("");
    }

    private boolean isPureSource(String relativePath) {
        String normalized = relativePath.replace('\\', '/');
        return normalized.startsWith("common/dto/") || normalized.startsWith("common/validation/")
                || normalized.startsWith("token/model/") || normalized.equals("routing/RoutingRule.java");
    }

    private String simpleName(String content) {
        return content.lines().filter(line -> line.startsWith("public ") || line.startsWith("final "))
                .map(line -> line.substring(line.lastIndexOf(' ') + 1).replace("{", "").trim()).findFirst().orElse("");
    }

    private List<String> importsOf(String content) {
        return content.lines().filter(line -> line.startsWith("import "))
                .map(line -> line.substring("import ".length()).replace("static ", "").replace(";", "").trim())
                .toList();
    }

    /** Consumidor de archivos Java del test de arquitectura. */
    @FunctionalInterface
    private interface FileConsumer {
        void accept(String relativePath, String content);
    }
}
