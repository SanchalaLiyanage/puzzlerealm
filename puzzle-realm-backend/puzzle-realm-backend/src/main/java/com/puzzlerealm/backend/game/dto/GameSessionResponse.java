package com.puzzlerealm.backend.game.dto;

import com.puzzlerealm.backend.game.domain.*;
import java.time.Instant;
import java.util.UUID;

public record GameSessionResponse(UUID id, GameType gameType, Difficulty difficulty, GameSessionStatus status,
        int remainingLives, int score, Instant deadline, RecoveryStatusResponse recovery) {
}
