package com.puzzlerealm.backend.codebreak.dto;

import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import java.time.Instant;
import java.util.UUID;

public record CodebreakGuessResponse(UUID requestId, String guess, int exactMatches, int misplacedMatches,
                                    int attemptNumber, GameRoundStatus roundStatus, Instant createdAt, CodebreakCompletionResponse completion) { }
