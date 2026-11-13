package com.puzzlerealm.backend.oceanquest.domain;

import com.puzzlerealm.backend.game.domain.Difficulty;

/**
 * One configurable Ocean Quest mission. Difficulty is application-controlled: the Fish API cannot be asked for
 * harder pictures, so difficulty is expressed through the clock, the attempt budget and the point value.
 */
public record MissionDefinition(String code, String name, String tagline, Difficulty difficulty,
        int challengeCount,
        int secondsPerChallenge, int maxAttempts, int basePoints, String unlockAfter) {
    public MissionDefinition {
        if (code == null || code.isBlank() || challengeCount < 1 || secondsPerChallenge < 5 || maxAttempts < 1
                || basePoints < 1) {
            throw new IllegalArgumentException("Invalid Ocean Quest mission");
        }
    }
}
