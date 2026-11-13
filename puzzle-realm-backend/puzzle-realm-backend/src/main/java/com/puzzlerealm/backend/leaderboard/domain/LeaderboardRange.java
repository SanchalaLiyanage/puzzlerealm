package com.puzzlerealm.backend.leaderboard.domain;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;

/** Calendar windows in UTC. The lower bound is inclusive and applies to the score-award timestamp. */
public enum LeaderboardRange {
    DAILY, WEEKLY, MONTHLY, ALL_TIME;

    /** Start of the window containing {@code now}, or null for all time. Weeks start on Monday. */
    public Instant since(Instant now) {
        LocalDate today = now.atZone(ZoneOffset.UTC).toLocalDate();
        return switch (this) {
        case DAILY -> today.atStartOfDay().toInstant(ZoneOffset.UTC);
        case WEEKLY -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay()
                .toInstant(ZoneOffset.UTC);
        case MONTHLY -> today.withDayOfMonth(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        case ALL_TIME -> null;
        };
    }
}
