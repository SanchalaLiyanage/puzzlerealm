package com.puzzlerealm.backend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.puzzlerealm.backend.fishgame.client.FishGameApiClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** The consolidated schema as Flyway builds it, and the database-side rules the code relies on. */
@SpringBootTest
class PostgresFlywayIT extends PostgresIntegrationTestSupport {
    /** Exactly these tables (plus Flyway's own history); statistics are a view. */
    private static final List<String> TABLES = List.of("players", "external_identities", "game_sessions",
            "game_rounds", "challenges", "attempts", "ocean_quest_runs", "point_ledger", "player_achievements",
            "domain_event_outbox");

    /** These tests are about the database; the provider client is not needed. */
    @MockBean
    FishGameApiClient fishApi;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void flywayCreatesTheConsolidatedSchema() {
        List<String> actual = jdbc.queryForList(
                "select table_name from information_schema.tables where table_schema='public' and table_type='BASE TABLE' and table_name <> 'flyway_schema_history' order by table_name",
                String.class);
        assertEquals(TABLES.stream().sorted().toList(), actual);
        Integer view = jdbc.queryForObject(
                "select count(*) from information_schema.views where table_schema='public' and table_name='player_game_statistics'",
                Integer.class);
        assertEquals(1, view);
    }

    @Test
    void recoveryStateStillLivesOnTheSession() {
        Integer recoveryColumn = jdbc.queryForObject(
                "select count(*) from information_schema.columns where table_schema='public' and table_name='game_sessions' and column_name='recovery_source_round_id'",
                Integer.class);
        assertTrue(recoveryColumn != null && recoveryColumn == 1);
    }

    @Test
    void theDatabaseEnforcesTheRulesTheServicesRelyOn() {
        UUID player = player("flyway-it-" + UUID.randomUUID().toString().substring(0, 8));
        try {
            // one achievement per player
            jdbc.update("insert into player_achievements values (?, ?, 'FIRST_WIN', now())", UUID.randomUUID(), player);
            assertThrows(DataIntegrityViolationException.class, () -> jdbc
                    .update("insert into player_achievements values (?, ?, 'FIRST_WIN', now())", UUID.randomUUID(), player));

            // one credit per outbox event, and a ledger row is either an EARN with an event or a SPEND with a reward
            UUID event = UUID.randomUUID();
            jdbc.update("insert into point_ledger values (?, ?, 'EARN', 10, 'CODEBREAK', ?, null, now())",
                    UUID.randomUUID(), player, event);
            assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                    "insert into point_ledger values (?, ?, 'EARN', 10, 'CODEBREAK', ?, null, now())", UUID.randomUUID(), player, event));
            assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                    "insert into point_ledger values (?, ?, 'SPEND', 5, 'REDEMPTION', null, null, now())", UUID.randomUUID(), player));

            // one active Ocean Quest run per player and mission
            jdbc.update("insert into ocean_quest_runs values (?, ?, 'CORAL_FRONTIER', 'ACTIVE', 3, 0, 0, 0, 0, 0, now(), null)",
                    UUID.randomUUID(), player);
            assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                    "insert into ocean_quest_runs values (?, ?, 'CORAL_FRONTIER', 'ACTIVE', 3, 0, 0, 0, 0, 0, now(), null)",
                    UUID.randomUUID(), player));

            // an attempt belongs to exactly one parent
            assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                    "insert into attempts (id, kind, request_id, attempt_number, correct, detail, created_at) values (?, 'CODEBREAK', ?, 1, false, '{}'::jsonb, now())",
                    UUID.randomUUID(), UUID.randomUUID()));
        } finally {
            jdbc.update("delete from ocean_quest_runs where player_id = ?", player);
            jdbc.update("delete from point_ledger where player_id = ?", player);
            jdbc.update("delete from player_achievements where player_id = ?", player);
            jdbc.update("delete from players where id = ?", player);
        }
    }

    private UUID player(String name) {
        UUID id = UUID.randomUUID();
        jdbc.update(
                "insert into players (id, user_id, email, username, password_hash, role, enabled, display_name, avatar_key, level, experience_points, created_at, updated_at) "
                        + "values (?, ?, ?, ?, 'hash', 'PLAYER', true, ?, 'default', 1, 0, now(), now())",
                id, UUID.randomUUID(), name + "@example.test", name, name);
        return id;
    }
}
