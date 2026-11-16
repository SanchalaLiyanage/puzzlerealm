package com.puzzlerealm.backend.fishrescue.service;

import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeRepository;
import com.puzzlerealm.backend.game.service.RecoveryStatusSource;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Fish Rescue's implementation of the game module's {@link RecoveryStatusSource} port. */
@Component
public class FishRescueRecoveryStatusSource implements RecoveryStatusSource {
    private final FishRescueChallengeRepository challenges;
    private final Clock clock;

    public FishRescueRecoveryStatusSource(FishRescueChallengeRepository challenges, Clock clock) {
        this.challenges = challenges;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Snapshot forSourceRound(UUID sourceRoundId) {
        var row = challenges.findBySourceRoundId(sourceRoundId).orElse(null);
        // A row that is still only a reservation is "in progress" while its lease holds; it is not yet a challenge.
        boolean inProgress = row != null && row.getStatus() == FishRescueChallengeStatus.RESERVED
                && clock.instant().isBefore(row.getLeaseExpiresAt());
        var challenge = row != null && row.isIssued() ? row : null;
        return new Snapshot(challenge == null ? null : challenge.getId(),
                challenge == null ? null : challenge.getStatus().name(), inProgress);
    }
}
