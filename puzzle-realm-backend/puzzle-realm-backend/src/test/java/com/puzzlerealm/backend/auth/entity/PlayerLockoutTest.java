package com.puzzlerealm.backend.auth.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PlayerLockoutTest {
    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");
    private static final Duration LOCK = Duration.ofMinutes(15);

    private Player user() {
        return new Player("a@b.c", "alice", "hash", T0);
    }

    @Test
    void locksOnlyAfterMaxConsecutiveFailures() {
        Player u = user();
        for (int i = 0; i < 4; i++)
            assertFalse(u.recordFailedLogin(T0, 5, LOCK));
        assertFalse(u.isLocked(T0));
        assertTrue(u.recordFailedLogin(T0, 5, LOCK));
        assertTrue(u.isLocked(T0.plusSeconds(1)));
        assertEquals(T0.plus(LOCK), u.getLockedUntil());
    }

    @Test
    void lockExpiresAndCounterRestarts() {
        Player u = user();
        for (int i = 0; i < 5; i++)
            u.recordFailedLogin(T0, 5, LOCK);
        Instant later = T0.plus(LOCK).plusSeconds(1);
        assertFalse(u.isLocked(later));
        assertFalse(u.recordFailedLogin(later, 5, LOCK));
    }

    @Test
    void successfulLoginClearsFailures() {
        Player u = user();
        for (int i = 0; i < 4; i++)
            u.recordFailedLogin(T0, 5, LOCK);
        u.recordSuccessfulLogin(T0);
        assertFalse(u.recordFailedLogin(T0, 5, LOCK));
        assertNull(u.getLockedUntil());
    }
}
