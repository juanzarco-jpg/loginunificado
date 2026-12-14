package com.monex.auth.config;

import com.monex.auth.common.security.PlaceholderSecretResolver;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Beans de soporte de la resolucion de secretos (specs/architecture 4.3).
 *
 * <p>
 * Los secretos se resuelven en runtime desde OpenShift Secrets; el repositorio no contiene valores (RNF-001, DEC-004).
 */
@Configuration
public class OpenShiftSecretsConfig {

    @Bean
    public PlaceholderSecretResolver placeholderSecretResolver(SecretsProperties properties) {
        return new PlaceholderSecretResolver(properties);
    }
}
