package com.puzzlerealm.backend.game.dto;

import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import java.time.Instant;
import java.util.UUID;

public record GameRoundResponse(UUID roundId, int roundNumber, GameRoundStatus status, Instant startedAt,
        Instant deadlineAt, int attemptsUsed, int maxAttempts) {
}
