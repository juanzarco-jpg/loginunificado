package com.monex.auth.config;

import com.monex.auth.common.security.RequestContextFilter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Cadena de filtros de seguridad de la fachada (specs/architecture 3 y 7).
 *
 * <p>
 * Configuracion minima de F0: resource server JWT parametrizado, endpoints de observabilidad publicos, las rutas de
 * documentacion OpenAPI 3 (US-002) y una ruta interna protegida que permite verificar AC-05. Los flujos OIDC y SAML
 * reales pertenecen a F3.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final RequestContextFilter requestContextFilter;

    public SecurityConfig(RequestContextFilter requestContextFilter) {
        this.requestContextFilter = requestContextFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        // Rutas de documentacion OpenAPI 3 (US-002): el permitAll no crea los recursos;
                        // la no-exposicion en qa/prod la garantiza la deshabilitacion de springdoc.
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info",
                                "/actuator/prometheus")
                        .permitAll().requestMatchers("/api/v1/internal/**").authenticated().anyRequest()
                        .authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(Customizer.withDefaults()))
                .addFilterBefore(requestContextFilter, UsernamePasswordAuthenticationFilter.class).build();
    }
}
