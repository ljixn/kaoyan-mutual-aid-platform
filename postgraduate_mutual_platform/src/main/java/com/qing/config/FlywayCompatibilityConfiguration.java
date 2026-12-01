package com.qing.config;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
@ConditionalOnProperty(prefix = "spring.flyway", name = "enabled", havingValue = "true", matchIfMissing = true)
public class FlywayCompatibilityConfiguration {

    @Bean(initMethod = "migrate")
    public Flyway flyway(DataSource dataSource, org.springframework.core.env.Environment environment) {
        FluentConfiguration configuration = Flyway.configure()
                .dataSource(dataSource)
                .locations(environment.getProperty("spring.flyway.locations", "classpath:db/migration").split(","))
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .table(environment.getProperty("spring.flyway.table", "flyway_schema_history"))
                .validateOnMigrate(true);
        return new Flyway(configuration);
    }
}
