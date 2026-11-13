package com.puzzlerealm.backend.integration;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class PostgresFlywayIT extends PostgresIntegrationTestSupport {
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void flywayCreatesGameplayAndRecoverySchema() {
        List<String> expected = List.of("game_sessions", "game_rounds", "codebreak_puzzles",
                "codebreak_guesses",
                "word_scramble_puzzles", "word_scramble_attempts", "fish_rescue_challenges",
                "fish_rescue_challenge_reservations", "fish_rescue_attempts");
        for (String table : expected) {
            Integer count = jdbc.queryForObject(
                    "select count(*) from information_schema.tables where table_schema='public' and table_name=?",
                    Integer.class, table);
            assertTrue(count != null && count == 1, () -> "missing table " + table);
        }
        Integer recoveryColumn = jdbc.queryForObject(
                "select count(*) from information_schema.columns where table_schema='public' and table_name='game_sessions' and column_name='recovery_source_round_id'",
                Integer.class);
        assertTrue(recoveryColumn != null && recoveryColumn == 1);
    }
}
