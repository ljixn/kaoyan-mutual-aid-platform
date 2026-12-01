package com.qing.integration;

import org.testcontainers.containers.MySQLContainer;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.testcontainers.DockerClientFactory;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

public final class MySqlTestDatabase {
    private static MySQLContainer<?> container;

    private MySqlTestDatabase() {
    }

    private static synchronized String[] properties() {
        if (System.getenv("TEST_DB_URL") != null) {
            return new String[]{System.getenv("TEST_DB_URL"), System.getenv("TEST_DB_USERNAME"),
                    System.getenv("TEST_DB_PASSWORD")};
        }
        if (container == null) {
            container = new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("kaoyan_test").withUsername("test").withPassword("test").withReuse(false);
            container.start();
        }
        return new String[]{container.getJdbcUrl(), container.getUsername(), container.getPassword()};
    }

    public static class AvailableCondition implements ExecutionCondition {
        @Override
        public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
            if (System.getenv("TEST_DB_URL") != null) {
                return ConditionEvaluationResult.enabled("Explicit MySQL test database configured");
            }
            try {
                return DockerClientFactory.instance().isDockerAvailable()
                        ? ConditionEvaluationResult.enabled("Docker is available")
                        : ConditionEvaluationResult.disabled("Docker is unavailable; MySQL integration tests skipped");
            } catch (Throwable exception) {
                return ConditionEvaluationResult.disabled("Docker is unavailable; MySQL integration tests skipped");
            }
        }
    }

    public static class Initializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext context) {
            String[] database = properties();
            TestPropertyValues.of("spring.datasource.url=" + database[0],
                    "spring.datasource.username=" + database[1],
                    "spring.datasource.password=" + database[2]).applyTo(context.getEnvironment());
        }
    }
}
