package com.puzzlerealm.backend.game.dto;

import com.puzzlerealm.backend.game.domain.*;
import java.time.Instant;

public record TimeoutResponse(GameSessionStatus sessionStatus, GameRoundStatus roundStatus,
        int livesRemaining, Instant deadlineAt, Instant serverTime, boolean recoveryAvailable) {
}
