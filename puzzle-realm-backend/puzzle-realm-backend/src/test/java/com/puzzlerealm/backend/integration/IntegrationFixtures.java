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

    /** Deletes the users whose e-mail matches {@code emailPattern} together with all of their game data, in FK order. */
    static void purgeUsers(JdbcTemplate jdbc, String emailPattern) {
        String users = "select id from users where email like '" + emailPattern + "'";
        String players = "select id from player_profiles where user_id in (" + users + ")";
        String sessions = "select id from game_sessions where player_id in (" + players + ")";
        String rounds = "select id from game_rounds where game_session_id in (" + sessions + ")";
        String oqRuns = "select id from ocean_quest_runs where player_id in (" + players + ")";
        jdbc.update(
                "delete from processed_domain_events where event_id in (select id from domain_event_outbox where aggregate_id in ("
                        + oqRuns + ") or aggregate_id in (" + players + "))");
        jdbc.update("delete from domain_event_outbox where aggregate_id in (" + oqRuns
                + ") or aggregate_id in (" + players + ")");
        jdbc.update(
                "delete from ocean_quest_attempts where challenge_id in (select id from ocean_quest_challenges where run_id in ("
                        + oqRuns + "))");
        jdbc.update("delete from ocean_quest_challenges where run_id in (" + oqRuns + ")");
        jdbc.update("delete from ocean_quest_runs where player_id in (" + players + ")");
        jdbc.update("delete from ocean_quest_achievements where player_id in (" + players + ")");
        jdbc.update(
                "delete from processed_domain_events where event_id in (select id from domain_event_outbox where aggregate_id in ("
                        + sessions + "))");
        jdbc.update("delete from domain_event_outbox where aggregate_id in (" + sessions + ")");
        jdbc.update(
                "delete from fish_rescue_attempts where challenge_id in (select id from fish_rescue_challenges where game_session_id in ("
                        + sessions + "))");
        jdbc.update("delete from fish_rescue_challenges where game_session_id in (" + sessions + ")");
        jdbc.update(
                "delete from fish_rescue_challenge_reservations where game_session_id in (" + sessions + ")");
        jdbc.update("delete from word_scramble_attempts where round_id in (" + rounds + ")");
        jdbc.update("delete from word_scramble_puzzles where game_round_id in (" + rounds + ")");
        jdbc.update(
                "update game_sessions set recovery_source_round_id = null where id in (" + sessions + ")");
        jdbc.update("delete from game_rounds where game_session_id in (" + sessions + ")");
        jdbc.update("delete from game_sessions where player_id in (" + players + ")");
        jdbc.update("delete from player_game_statistics where player_id in (" + players + ")");
        jdbc.update("delete from score_awards where player_id in (" + players + ")");
        jdbc.update("delete from player_profiles where user_id in (" + users + ")");
        jdbc.update("delete from users where email like '" + emailPattern + "'");
    }
}
