package com.puzzlerealm.backend.wordscramble.dto;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * The current puzzle. {@code revealedAnswer} is only populated once the round can no longer be played
 * (solved, or lost for good); it is never present while the round is active or awaiting Fish Rescue.
 */
public record WordScrambleRoundResponse(
        UUID roundId, String scrambledLetters, int wordLength, Difficulty difficulty,
        int maxAttempts, int attemptsUsed, int remainingAttempts,
        Instant deadlineAt, Instant serverTime, GameRoundStatus status,
        String revealedAnswer, WordScrambleCompletionResponse completion) {
}
