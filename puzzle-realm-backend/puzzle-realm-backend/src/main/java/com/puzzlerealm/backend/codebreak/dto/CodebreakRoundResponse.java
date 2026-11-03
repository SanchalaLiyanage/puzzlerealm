package com.puzzlerealm.backend.codebreak.dto;

import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import java.time.Instant;
import java.util.UUID;

/** Deliberately excludes the server-side secret code. */
public record CodebreakRoundResponse(UUID roundId, int codeLength, int maxAttempts, int attemptsUsed,
                                     GameRoundStatus status, Instant deadlineAt) { }
