package com.monex.auth.registry;

import static org.assertj.core.api.Assertions.assertThat;

import com.monex.auth.common.dto.AuthenticationChannel;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de las vistas del catalogo de aplicaciones (specs/modules 4.4).
 *
 * <p>
 * Las vistas son inmutables y nunca exponen el valor de un secreto, solo su referencia.
 */
class RegistryViewsTest {

    @Test
    @DisplayName("ApplicationView normaliza colecciones nulas y copia defensivamente")
    void applicationViewNormalizesCollections() {
        List<String> redirectUris = new ArrayList<>(List.of("https://banca.monex.internal/auth/callback"));
        ApplicationView view = new ApplicationView("banca-personas", "Banca Personas", AuthenticationChannel.WSO2,
                ApplicationStatus.ACTIVE, "banca-cliente", "banca-personas-credential-dev", redirectUris,
                Set.of("urn:monex:banca-personas"), Duration.ofSeconds(900), 1);
        redirectUris.clear();

        assertThat(view.redirectUris()).containsExactly("https://banca.monex.internal/auth/callback");
        assertThat(view.allowedAudiences()).containsExactly("urn:monex:banca-personas");
        assertThat(view.tokenTtl()).isEqualTo(Duration.ofSeconds(900));
        assertThat(view.status()).isEqualTo(ApplicationStatus.ACTIVE);
    }

    @Test
    @DisplayName("ApplicationCommand copia colecciones de forma defensiva")
    void applicationCommandCopiesDefensively() {
        List<String> redirectUris = new ArrayList<>(List.of("https://banca.monex.internal/auth/callback"));
        ApplicationCommand command = new ApplicationCommand("banca-personas", "Banca Personas",
                AuthenticationChannel.WSO2, "banca-cliente", "banca-personas-credential-dev", redirectUris,
                Set.of("urn:monex:banca-personas"), Duration.ofSeconds(900));
        redirectUris.clear();

        assertThat(command.redirectUris()).isNotEmpty();
        assertThat(command.credentialSecretRef()).isEqualTo("banca-personas-credential-dev");
    }

    @Test
    @DisplayName("ApplicationHistoryView normaliza un snapshot nulo")
    void historyViewNormalizesSnapshot() {
        Instant changedAt = Instant.now();

        assertThat(new ApplicationHistoryView("banca-personas", null, changedAt, "operador-1")).satisfies(entry -> {
            assertThat(entry.snapshot()).isEmpty();
            assertThat(entry.changedAt()).isEqualTo(changedAt);
            assertThat(entry.changedBy()).isEqualTo("operador-1");
        });
    }

    @Test
    @DisplayName("ApplicationHistoryView copia el snapshot de forma defensiva")
    void historyViewCopiesSnapshotDefensively() {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("status", "ACTIVE");
        ApplicationHistoryView entry = new ApplicationHistoryView("banca-personas", snapshot, Instant.now(),
                "operador-1");
        snapshot.put("status", "INACTIVE");

        assertThat(entry.snapshot()).containsEntry("status", "ACTIVE");
    }
}
