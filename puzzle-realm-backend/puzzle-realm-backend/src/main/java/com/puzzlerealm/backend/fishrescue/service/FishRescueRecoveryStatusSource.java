package com.puzzlerealm.backend.fishrescue.service;

import com.puzzlerealm.backend.fishrescue.domain.FishRescueReservationStatus;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeRepository;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeReservationRepository;
import com.puzzlerealm.backend.game.service.RecoveryStatusSource;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Fish Rescue's implementation of the game module's {@link RecoveryStatusSource} port. */
@Component
public class FishRescueRecoveryStatusSource implements RecoveryStatusSource {
    private final FishRescueChallengeRepository challenges;
    private final FishRescueChallengeReservationRepository reservations;
    private final Clock clock;

    public FishRescueRecoveryStatusSource(FishRescueChallengeRepository challenges,
            FishRescueChallengeReservationRepository reservations, Clock clock) {
        this.challenges = challenges;
        this.reservations = reservations;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Snapshot forSourceRound(UUID sourceRoundId) {
        var challenge = challenges.findBySourceRoundId(sourceRoundId).orElse(null);
        var reservation = reservations.findBySourceRoundId(sourceRoundId).orElse(null);
        boolean inProgress = reservation != null
                && reservation.getStatus() == FishRescueReservationStatus.RESERVED
                && clock.instant().isBefore(reservation.getLeaseExpiresAt());
        return new Snapshot(
                challenge == null ? null : challenge.getId(),
                challenge == null ? null : challenge.getStatus().name(),
                inProgress);
    }
}
