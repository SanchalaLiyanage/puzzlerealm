package com.puzzlerealm.backend.fishrescue.dto;

import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

public final class FishRescueDtos {
    private FishRescueDtos() {
    }

    public record Start(@NotNull UUID gameSessionId) {
    }

    public record Answer(@NotNull UUID requestId, @NotNull @PositiveOrZero Integer fishCount) {
    }

    public record Challenge(UUID challengeId, String imageUrl, FishRescueChallengeStatus status,
            Instant expiresAt) {
    }

    public record Result(boolean correct, FishRescueChallengeStatus status, boolean recoveryGranted,
            Instant newDeadlineAt, Integer recoveriesRemaining) {
    }
}
