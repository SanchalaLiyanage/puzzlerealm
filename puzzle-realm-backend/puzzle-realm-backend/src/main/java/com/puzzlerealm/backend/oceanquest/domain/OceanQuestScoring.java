package com.puzzlerealm.backend.oceanquest.domain;

import java.time.Duration;

/** Pure, server-side scoring so every point is reproducible and testable. Missed, failed and timed-out challenges score 0. */
public final class OceanQuestScoring {
    private OceanQuestScoring() {
    }

    public record Breakdown(int base, int timeBonus, int attemptBonus, int streakBonus) {
        public int total() {
            return base + timeBonus + attemptBonus + streakBonus;
        }
    }

    /**
     * attemptsUsed counts attempts including the correct one; streakBefore is the number of
     * consecutive correct challenges before this one.
     */
    public static Breakdown score(MissionDefinition mission, Duration remaining, int attemptsUsed,
            int streakBefore, int maxStreakSteps) {
        double fraction = remainingFraction(mission, remaining);
        int base = mission.basePoints();
        int timeBonus = (int) Math.round(base * 0.5 * fraction);
        int spareAttempts = Math.max(0, mission.maxAttempts() - Math.max(1, attemptsUsed));
        int attemptBonus = spareAttempts * (base / 10);
        int streakBonus = Math.min(Math.max(0, streakBefore), maxStreakSteps) * (base / 20);
        return new Breakdown(base, timeBonus, attemptBonus, streakBonus);
    }

    public static double remainingFraction(MissionDefinition mission, Duration remaining) {
        return Math.max(0, Math.min(1, remaining.toMillis() / (mission.secondsPerChallenge() * 1000.0)));
    }
}
