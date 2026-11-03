package com.puzzlerealm.backend.game.dto;

import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import java.util.UUID;

/** Server-derived Fish Rescue availability; deliberately excludes reservation tokens and answer data. */
public record RecoveryStatusResponse(boolean available, UUID sourceRoundId, int recoveriesUsed,
        int recoveriesRemaining, UUID challengeId, FishRescueChallengeStatus challengeStatus,
        boolean reservationInProgress) { }
