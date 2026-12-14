package com.monex.auth.deploy;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * Validacion estructural de los manifiestos de ARO (AC-11, SCN-008).
 *
 * <p>
 * Verifica, sin desplegar nada: que los cinco manifiestos existen y son YAML valido, que el Deployment tiene replicas
 * multiples y probes sobre /actuator/health, que existe PDB y NetworkPolicy con deny por defecto, que la Route no
 * declara host publico y que ningun manifiesto contiene un valor de secreto (solo referencias).
 */
class DeployManifestsTest {

    private static final Path DEPLOY_DIR = repositoryRoot().resolve("deploy");

    private static final List<String> MANIFESTS = List.of("deployment.yaml", "poddisruptionbudget.yaml", "route.yaml",
            "networkpolicy.yaml", "secret-refs.example.yaml");

    private static Path repositoryRoot() {
        Path module = Path.of("").toAbsolutePath();
        return module.getParent() == null ? module : module.getParent();
    }

    @Test
    @DisplayName("Los cinco manifiestos existen y son YAML valido")
    void manifestsAreValidYaml() {
        Yaml yaml = new Yaml();
        for (String manifest : MANIFESTS) {
            Path file = DEPLOY_DIR.resolve(manifest);
            assertThat(file).as("manifiesto %s", manifest).exists();
            try (InputStream input = Files.newInputStream(file)) {
                Iterable<Object> documents = yaml.loadAll(input);
                assertThat(documents).as("documentos de %s", manifest).isNotEmpty();
                for (Object document : documents) {
                    assertThat(document).as("documento de %s", manifest).isInstanceOf(Map.class);
                }
            } catch (IOException exception) {
                throw new AssertionError("No se pudo leer " + manifest, exception);
            }
        }
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("El Deployment declara replicas multiples y probes de salud")
    void deploymentHasReplicasAndProbes() throws IOException {
        Map<String, Object> deployment = load("deployment.yaml");
        Map<String, Object> spec = (Map<String, Object>) deployment.get("spec");
        Map<String, Object> template = (Map<String, Object>) spec.get("template");
        Map<String, Object> podSpec = (Map<String, Object>) template.get("spec");
        List<Map<String, Object>> containers = (List<Map<String, Object>>) podSpec.get("containers");
        Map<String, Object> container = containers.get(0);

        assertThat(((Number) spec.get("replicas")).intValue()).isGreaterThanOrEqualTo(2);
        assertThat(container).containsKeys("readinessProbe", "livenessProbe", "startupProbe");
        assertThat(String.valueOf(container.get("readinessProbe"))).contains("readiness");
        assertThat(String.valueOf(container.get("livenessProbe"))).contains("liveness");
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("La Route no declara host publico: la exposicion la autoriza el WAF")
    void routeHasNoPublicHost() throws IOException {
        Map<String, Object> route = load("route.yaml");
        Map<String, Object> spec = (Map<String, Object>) route.get("spec");

        assertThat(spec).doesNotContainKey("host");
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("El PodDisruptionBudget existe y la NetworkPolicy deniega por defecto")
    void pdbAndNetworkPolicyArePresent() throws IOException {
        Map<String, Object> pdb = load("poddisruptionbudget.yaml");
        Map<String, Object> networkPolicy = load("networkpolicy.yaml");

        assertThat(String.valueOf(pdb.get("kind"))).isEqualTo("PodDisruptionBudget");
        assertThat(String.valueOf(networkPolicy.get("kind"))).isEqualTo("NetworkPolicy");
        Map<String, Object> spec = (Map<String, Object>) networkPolicy.get("spec");
        assertThat((List<String>) spec.get("policyTypes")).contains("Ingress", "Egress");
    }

    @Test
    @DisplayName("Ningun manifiesto contiene un valor de secreto")
    void manifestsContainNoSecretValues() throws IOException {
        List<String> offenders = new java.util.ArrayList<>();
        try (Stream<Path> paths = Files.list(DEPLOY_DIR)) {
            paths.filter(path -> path.toString().endsWith(".yaml")).forEach(path -> {
                try {
                    for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                        String lower = line.toLowerCase(Locale.ROOT).trim();
                        if (isSecretAssignment(lower)) {
                            offenders.add(path.getFileName() + " -> " + line.trim());
                        }
                    }
                } catch (IOException exception) {
                    throw new AssertionError(exception);
                }
            });
        }
        assertThat(offenders).as("Los manifiestos solo contienen referencias").isEmpty();
    }

    /**
     * Indica si la linea asigna un valor de secreto. La cabecera de seccion (por ejemplo {@code stringData:} en la
     * plantilla de referencias) tiene el valor vacio y no cuenta como asignacion.
     *
     * @param lowerLine
     *            linea en minusculas y sin sangria
     * @return {@code true} si la linea asigna un valor de secreto
     */
    private boolean isSecretAssignment(String lowerLine) {
        for (String key : List.of("password:", "private_key:", "client_secret:", "stringdata:")) {
            if (lowerLine.startsWith(key)) {
                String value = lowerLine.substring(key.length()).trim();
                if (!value.isEmpty() && !value.equals("\"\"") && !value.equals("''")) {
                    return true;
                }
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> load(String manifest) throws IOException {
        try (InputStream input = Files.newInputStream(DEPLOY_DIR.resolve(manifest))) {
            return (Map<String, Object>) new Yaml().load(input);
        }
    }
}
