package com.star.springcopilot;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * Starts a throwaway PostgreSQL (same version as the dev container) loaded with db/schema.sql and db/data.sql,
 * and points the app's DataSource at it. Tests never touch the springCopilotClassRoomTest database.
 * Spring caches the test context, so all integration tests share one container per run.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:17")
                .withCopyFileToContainer(MountableFile.forClasspathResource("db/schema.sql"), "/docker-entrypoint-initdb.d/01-schema.sql")
                .withCopyFileToContainer(MountableFile.forClasspathResource("db/data.sql"), "/docker-entrypoint-initdb.d/02-data.sql");
    }
}
