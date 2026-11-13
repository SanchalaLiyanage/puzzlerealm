package com.puzzlerealm.backend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.auth.repository.UserRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

@SpringBootTest
class UserRepositoryPostgresIT extends PostgresIntegrationTestSupport {
    @Autowired
    UserRepository users;

    @Test
    void persistsAndEnforcesUniqueEmailConstraint() {
        User first = users
                .saveAndFlush(new User("postgres-it@example.test", "postgres-it", "hash", Instant.EPOCH));
        assertEquals(first.getId(), users.findByEmail("postgres-it@example.test").orElseThrow().getId());
        assertThrows(DataIntegrityViolationException.class,
                () -> users.saveAndFlush(
                        new User("postgres-it@example.test", "another-user", "hash", Instant.EPOCH)));
    }
}
