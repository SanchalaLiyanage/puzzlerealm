package com.puzzlerealm.backend.wordscramble.dto;

import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import java.time.Instant;
import java.util.UUID;

public record WordScrambleAttemptResponse(UUID attemptId, UUID requestId, int attemptNumber,
        String submittedAnswer, boolean correct, int remainingAttempts, GameRoundStatus roundStatus,
        Integer earnedScore, Instant createdAt) {
}
