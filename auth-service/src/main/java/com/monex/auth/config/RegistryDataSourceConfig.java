package com.monex.auth.config;

import com.monex.auth.common.security.PlaceholderSecretResolver;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Fuente de datos de la Base de Datos Interna de Aplicaciones (specs/modules 3.3).
 *
 * <p>
 * La contrasena no viaja en la configuracion: se resuelve en runtime desde OpenShift Secrets (RNF-001, DEC-004). Si el
 * secreto obligatorio no esta disponible, el arranque falla de inmediato (fail-fast).
 *
 * <p>
 * En modo standalone (US-003, {@code monex.stub.standalone=true}, opt-in de desarrollo local) el bean no se crea: el
 * proceso arranca sin base de datos y el arranque de Flyway queda omitido junto con el auto-config de JPA.
 */
@Configuration
@ConditionalOnProperty(name = StubProperties.STANDALONE_PROPERTY, havingValue = "false", matchIfMissing = true)
public class RegistryDataSourceConfig {

    @Bean
    @ConditionalOnMissingBean(DataSource.class)
    public DataSource registryDataSource(RegistryProperties properties, PlaceholderSecretResolver secretResolver) {
        RegistryProperties.Datasource datasource = properties.getDatasource();
        String passwordReference = datasource.getPasswordFile() != null && !datasource.getPasswordFile().isBlank()
                ? datasource.getPasswordFile()
                : datasource.getPasswordSecretRef();
        String password = secretResolver.require(passwordReference, "contrasena de la base de datos interna");

        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(datasource.getUrl());
        dataSource.setUsername(datasource.getUsername());
        dataSource.setPassword(password);
        dataSource.setDriverClassName(datasource.getDriverClassName());
        dataSource.setMaximumPoolSize(datasource.getMaxPoolSize());
        dataSource.setPoolName("monex-auth-registry");
        return dataSource;
    }
}
