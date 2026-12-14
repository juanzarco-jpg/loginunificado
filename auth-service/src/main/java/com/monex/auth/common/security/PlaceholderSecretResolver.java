package com.monex.auth.common.security;

import com.monex.auth.config.SecretsProperties;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Resolucion de secretos por referencia, nunca por valor (specs/architecture 4.3, DEC-004).
 *
 * <p>
 * Soporta dos formas de referencia (specs/modules 3.3):
 * <ul>
 * <li>ruta de archivo montado por OpenShift Secrets: {@code /etc/monex/secrets/...}</li>
 * <li>nombre del Secret, resuelto contra la raiz de secretos montados o como variable de entorno con el prefijo
 * configurado</li>
 * </ul>
 *
 * <p>
 * Nunca se resuelve desde properties planas: el valor de un secreto no viaja en la configuracion.
 */
public class PlaceholderSecretResolver {

    private static final Logger log = LoggerFactory.getLogger(PlaceholderSecretResolver.class);

    private final SecretsProperties properties;

    public PlaceholderSecretResolver(SecretsProperties properties) {
        this.properties = properties;
    }

    /**
     * Resuelve el valor de un secreto referenciado.
     *
     * @param reference
     *            nombre del Secret o ruta del archivo montado
     * @return el valor, o vacio si la referencia no resuelve
     */
    public Optional<String> resolve(String reference) {
        if (reference == null || reference.isBlank()) {
            return Optional.empty();
        }
        String trimmed = reference.trim();
        if (isAbsolutePath(trimmed)) {
            return readFile(Path.of(trimmed));
        }
        return resolveByName(trimmed);
    }

    /**
     * Resuelve un secreto obligatorio y falla de forma explicita si no esta disponible.
     *
     * @param reference
     *            referencia del secreto
     * @param description
     *            descripcion legible del secreto, usada en el mensaje de fallo
     * @return el valor del secreto
     * @throws MissingSecretException
     *             si el secreto no esta disponible
     */
    public String require(String reference, String description) {
        return resolve(reference).orElseThrow(() -> new MissingSecretException(description, reference));
    }

    /**
     * Indica si la referencia es una ruta absoluta de archivo montado, y no un nombre de Secret.
     *
     * <p>
     * Se aceptan tanto las rutas POSIX ({@code /etc/monex/secrets/...}) como las de Windows ({@code C:\...}), de modo
     * que el mismo codigo funciona en ARO y en el entorno local.
     *
     * @param reference
     *            referencia a comprobar
     * @return {@code true} si es una ruta absoluta
     */
    private boolean isAbsolutePath(String reference) {
        if (reference.startsWith("/")) {
            return true;
        }
        try {
            return Path.of(reference).isAbsolute();
        } catch (java.nio.file.InvalidPathException exception) {
            return false;
        }
    }

    private Optional<String> resolveByName(String name) {
        Optional<String> fromFile = readFile(Path.of(properties.getMountRoot()).resolve(name));
        if (fromFile.isPresent()) {
            return fromFile;
        }
        String envName = properties.getEnvPrefix() + name.toUpperCase(Locale.ROOT).replace('-', '_');
        String value = System.getenv(envName);
        if (value == null || value.isBlank()) {
            log.warn("secret_not_resolved ref={} env={}", name, envName);
            return Optional.empty();
        }
        return Optional.of(value);
    }

    private Optional<String> readFile(Path path) {
        if (!Files.isReadable(path)) {
            log.warn("secret_file_not_readable path={}", path);
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readString(path, StandardCharsets.UTF_8).trim());
        } catch (IOException exception) {
            log.warn("secret_file_read_failed path={}", path, exception);
            return Optional.empty();
        }
    }

    /**
     * Excepcion de arranque por secreto obligatorio ausente (fail-fast, RNF-001).
     */
    public static class MissingSecretException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        public MissingSecretException(String description, String reference) {
            super("Falta el secreto obligatorio '" + description + "' (referencia: " + reference
                    + "). El arranque se aborta: no se usan valores por defecto inseguros.");
        }
    }
}
