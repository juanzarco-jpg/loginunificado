package com.monex.auth.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManagerFactory;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

/**
 * Prueba de arranque local autónomo del stub de login (US-003, AC-03, AC-05; SCN-005).
 *
 * <p>
 * Arranca el contexto completo con {@code monex.stub.standalone=true}, sin secretos ni PostgreSQL: verifica que no se
 * crean {@code DataSource} ni {@code EntityManagerFactory} y que el endpoint de dev responde 200 sin credenciales.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "monex.stub.standalone=true")
@ActiveProfiles("dev")
class StubStandaloneIT {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    @DisplayName("Standalone arranca sin DataSource ni JPA y permite invocar el stub sin secretos")
    void standaloneStartsWithoutDatabaseOrSecrets() {
        assertThat(applicationContext.getBeansOfType(DataSource.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(EntityManagerFactory.class)).isEmpty();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = restTemplate.postForEntity("/api/v1/stub/login",
                new HttpEntity<>("{\"id\":\"req-standalone\",\"app\":\"banca-personas\"}", headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("STUB_IN_CONSTRUCTION", "banca-personas");
    }
}
