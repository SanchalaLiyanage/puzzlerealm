package com.puzzlerealm.backend.integration;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.PostgreSQLContainer;

/** Shared plumbing for the PostgreSQL integration tests: database selection and removal of every row a test created. */
final class IntegrationFixtures {
    private static PostgreSQLContainer<?> container;

    private IntegrationFixtures() {
    }

    /**
     * A disposable Testcontainers PostgreSQL by default, or an existing local PostgreSQL when
     * {@code PUZZLEREALM_IT_DATABASE_URL} (+ {@code _USERNAME} / {@code _PASSWORD}) is set.
     */
    static synchronized void database(DynamicPropertyRegistry registry) {
        String url = System.getenv("PUZZLEREALM_IT_DATABASE_URL");
        if (url != null && !url.isBlank()) {
            registry.add("spring.datasource.url", () -> url);
            registry.add("spring.datasource.username",
                    () -> envOr("PUZZLEREALM_IT_DATABASE_USERNAME", "puzzlerealm"));
            registry.add("spring.datasource.password",
                    () -> envOr("PUZZLEREALM_IT_DATABASE_PASSWORD", "puzzlerealm"));
        } else {
            if (container == null) {
                container = new PostgreSQLContainer<>("postgres:16-alpine");
                container.start();
            }
            registry.add("spring.datasource.url", container::getJdbcUrl);
            registry.add("spring.datasource.username", container::getUsername);
            registry.add("spring.datasource.password", container::getPassword);
        }
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.flyway.enabled", () -> true);
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isBlank() ? fallback : v;
    }

    /** Deletes the players whose e-mail matches {@code emailPattern} together with all of their game data, in FK order. */
    static void purgeUsers(JdbcTemplate jdbc, String emailPattern) {
        String players = "select id from players where email like '" + emailPattern + "'";
        String sessions = "select id from game_sessions where player_id in (" + players + ")";
        String rounds = "select id from game_rounds where game_session_id in (" + sessions + ")";
        String oqRuns = "select id from ocean_quest_runs where player_id in (" + players + ")";
        String challenges = "select id from challenges where player_id in (" + players + ")";
        jdbc.update("delete from domain_event_outbox where aggregate_id in (" + oqRuns + ") or aggregate_id in ("
                + players + ") or aggregate_id in (" + sessions + ")");
        jdbc.update("delete from attempts where challenge_id in (" + challenges + ") or round_id in (" + rounds + ")");
        jdbc.update("delete from challenges where player_id in (" + players + ")");
        jdbc.update("delete from ocean_quest_runs where player_id in (" + players + ")");
        jdbc.update("delete from player_achievements where player_id in (" + players + ")");
        jdbc.update("delete from point_ledger where player_id in (" + players + ")");
        jdbc.update("update game_sessions set recovery_source_round_id = null where id in (" + sessions + ")");
        jdbc.update("delete from game_rounds where game_session_id in (" + sessions + ")");
        jdbc.update("delete from game_sessions where player_id in (" + players + ")");
        jdbc.update("delete from external_identities where user_id in (select user_id from players where email like '"
                + emailPattern + "')");
        jdbc.update("delete from players where email like '" + emailPattern + "'");
    }
}
