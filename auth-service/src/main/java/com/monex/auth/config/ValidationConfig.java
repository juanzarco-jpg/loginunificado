package com.monex.auth.config;

import com.monex.auth.common.validation.RedirectUriValidator;

import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Beans de los validadores compartidos de M0 (specs/modules 3.2).
 *
 * <p>
 * Una sola implementacion por validador, usada por M1, M6 y M7: no se duplican por modulo.
 */
@Configuration
public class ValidationConfig {

    @Bean
    public RedirectUriValidator redirectUriValidator(RegistryProperties registryProperties) {
        return new RedirectUriValidator(Set.copyOf(registryProperties.getAllowedRedirectHosts()),
                registryProperties.isAllowHttpRedirects());
    }
}
