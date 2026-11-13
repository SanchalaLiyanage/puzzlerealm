package com.puzzlerealm.backend.event.model;

import java.time.Instant;
import java.util.UUID;

/** Payloads of the Ocean Quest domain events. They carry facts only; consumers never call back into the game. */
public final class OceanQuestEvents {
    private OceanQuestEvents() {
    }

    /** A challenge reached a terminal state. The outcome is SOLVED, FAILED or TIMED_OUT. */
    public record ChallengeClosed(UUID eventId, UUID runId, UUID challengeId, UUID playerId,
            String missionCode, String outcome,
            int points, int streak, double timeRemainingFraction, Instant occurredAt) {
    }

    public record MissionCompleted(UUID eventId, UUID runId, UUID playerId, String missionCode,
            boolean passed, boolean perfect,
            int score, int correct, int total, int bestStreak, Instant occurredAt) {
    }

    public record AchievementUnlocked(UUID eventId, UUID playerId, String code, Instant occurredAt) {
    }
}
