package com.puzzlerealm.backend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.auth.repository.PlayerRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.puzzlerealm.backend.fishgame.client.FishGameApiClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataIntegrityViolationException;

@SpringBootTest
class PlayerRepositoryPostgresIT extends PostgresIntegrationTestSupport {
    /** These tests are about the database; the provider client is not needed. */
    @MockBean
    FishGameApiClient fishApi;

    @Autowired
    PlayerRepository players;

    @Test
    void persistsAndEnforcesUniqueEmailConstraint() {
        Player first = players
                .saveAndFlush(new Player("postgres-it@example.test", "postgres-it", "hash", Instant.EPOCH));
        assertEquals(first.getId(), players.findByEmail("postgres-it@example.test").orElseThrow().getId());
        assertEquals(first.getUserId(), players.findByUserId(first.getUserId()).orElseThrow().getUserId());
        assertThrows(DataIntegrityViolationException.class,
                () -> players.saveAndFlush(
                        new Player("postgres-it@example.test", "another-user", "hash", Instant.EPOCH)));
    }
}
