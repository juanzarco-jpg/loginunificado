package com.monex.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Punto de entrada del microservicio fachada {@code auth} (M1) del namespace {@code authenticator}.
 *
 * <p>
 * La aplicacion hospeda en un unico proceso los modulos M0..M6 (specs/modules 1) y arranca con perfil de ambiente
 * explicito: {@code SPRING_PROFILES_ACTIVE} debe ser {@code dev}, {@code qa} o {@code prod}. Si falta, el arranque
 * falla con mensaje explicito (specs/architecture 4.2).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class AuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}
