package com.puzzlerealm.backend.integration;

import org.junit.jupiter.api.TestInstance;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Real PostgreSQL, never an in-memory substitute: a disposable Testcontainers database by default, or the local
 * PostgreSQL named by {@code PUZZLEREALM_IT_DATABASE_URL}. The choice lives in {@link IntegrationFixtures}, so every
 * integration test selects its database the same way.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class PostgresIntegrationTestSupport {
    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        IntegrationFixtures.database(registry);
    }
}
