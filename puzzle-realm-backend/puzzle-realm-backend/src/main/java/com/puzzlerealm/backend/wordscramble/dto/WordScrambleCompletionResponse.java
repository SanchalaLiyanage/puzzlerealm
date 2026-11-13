package com.puzzlerealm.backend.wordscramble.dto;

import com.puzzlerealm.backend.game.domain.Difficulty;
import java.time.Instant;
import java.util.UUID;

/** Server-computed reward breakdown for a solved round. */
public record WordScrambleCompletionResponse(
        UUID roundId, Difficulty difficulty, int attemptsUsed, int attemptsRemaining,
        int baseScore, int attemptBonus, int timeBonus, int totalEarnedScore, int sessionAccumulatedScore,
        Instant completedAt) {
}
