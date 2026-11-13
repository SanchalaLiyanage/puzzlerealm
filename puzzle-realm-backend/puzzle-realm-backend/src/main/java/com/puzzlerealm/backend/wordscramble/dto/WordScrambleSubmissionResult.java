package com.puzzlerealm.backend.wordscramble.dto;

import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import java.time.Instant;
import java.util.UUID;

public record WordScrambleSubmissionResult(
        UUID requestId, String submittedAnswer, boolean correct, int attemptNumber, int attemptsRemaining,
        GameRoundStatus roundStatus, Instant createdAt, WordScrambleCompletionResponse completion) {
}
