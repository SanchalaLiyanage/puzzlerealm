package com.puzzlerealm.backend.codebreak.dto;

import com.puzzlerealm.backend.game.domain.*;
import java.time.Instant;
import java.util.UUID;

public record CodebreakCompletionResponse(UUID roundId, GameRoundStatus roundStatus, Difficulty difficulty,
        int attemptsUsed, int attemptsRemaining, int baseScore, int attemptBonus, int timeBonus,
        int totalEarnedScore, int sessionAccumulatedScore, Instant completedAt) {
}
