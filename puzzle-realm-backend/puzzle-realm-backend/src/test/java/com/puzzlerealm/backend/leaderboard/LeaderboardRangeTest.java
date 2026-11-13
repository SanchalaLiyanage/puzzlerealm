package com.puzzlerealm.backend.leaderboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.puzzlerealm.backend.leaderboard.domain.LeaderboardRange;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LeaderboardRangeTest {
    // Wednesday 2026-06-10
    private static final Instant NOW = Instant.parse("2026-06-10T15:45:00Z");

    @Test
    void dailyStartsAtUtcMidnight() {
        assertEquals(Instant.parse("2026-06-10T00:00:00Z"), LeaderboardRange.DAILY.since(NOW));
    }

    @Test
    void weeklyStartsOnTheMondayOfTheCurrentWeek() {
        assertEquals(Instant.parse("2026-06-08T00:00:00Z"), LeaderboardRange.WEEKLY.since(NOW));
        assertEquals(Instant.parse("2026-06-08T00:00:00Z"),
                LeaderboardRange.WEEKLY.since(Instant.parse("2026-06-08T00:00:00Z")),
                "a Monday starts its own week");
        assertEquals(Instant.parse("2026-06-08T00:00:00Z"),
                LeaderboardRange.WEEKLY.since(Instant.parse("2026-06-14T23:59:59Z")),
                "Sunday still belongs to that week");
    }

    @Test
    void monthlyStartsOnTheFirst() {
        assertEquals(Instant.parse("2026-06-01T00:00:00Z"), LeaderboardRange.MONTHLY.since(NOW));
    }

    @Test
    void allTimeHasNoLowerBound() {
        assertNull(LeaderboardRange.ALL_TIME.since(NOW));
    }
}
