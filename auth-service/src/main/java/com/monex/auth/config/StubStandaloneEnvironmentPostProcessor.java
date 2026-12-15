package com.monex.auth.config;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Aplica las exclusiones de auto-configuracion solo para el modo standalone local del stub (US-003).
 *
 * <p>
 * Se ejecuta despues de cargar {@code application.yml}, cuando {@code monex.stub.standalone} ya esta resuelta, y antes
 * de importar las auto-configuraciones. En modo standalone excluye DataSource, Flyway y JPA para que el proceso pueda
 * arrancar sin base de datos; con el valor predeterminado {@code false}, la configuracion de despliegue no cambia.
 */
public final class StubStandaloneEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String STANDALONE_PROPERTY = StubProperties.STANDALONE_PROPERTY;

    private static final String AUTOCONFIGURE_EXCLUDE = "spring.autoconfigure.exclude";

    private static final Set<String> STANDALONE_EXCLUSIONS = Set.of(
            "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration",
            "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration",
            "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration",
            "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration",
            "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration");

    @Override
    public int getOrder() {
        return ConfigDataEnvironmentPostProcessor.ORDER + 1;
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (!Boolean.parseBoolean(environment.getProperty(STANDALONE_PROPERTY, "false"))) {
            return;
        }

        Set<String> exclusions = new LinkedHashSet<>();
        String configuredExclusions = environment.getProperty(AUTOCONFIGURE_EXCLUDE, "");
        for (String exclusion : configuredExclusions.split(",")) {
            if (!exclusion.isBlank()) {
                exclusions.add(exclusion.trim());
            }
        }
        exclusions.addAll(STANDALONE_EXCLUSIONS);

        String exclusionsProperty = exclusions.stream().collect(Collectors.joining(","));
        environment.getPropertySources().addFirst(new MapPropertySource("monexStubStandaloneAutoConfiguration",
                Map.of(AUTOCONFIGURE_EXCLUDE, exclusionsProperty)));
    }
}
