package com.puzzlerealm.backend.game.service;

import java.util.UUID;

/**
 * Port owned by the game module: read-only recovery state for a round that ended in
 * {@code RECOVERY_PENDING}. Implemented by the Fish Rescue module so the game module never
 * imports Fish Rescue repositories or enums.
 */
public interface RecoveryStatusSource {

    /** Recovery attempt state for a source round. All fields are empty when nothing started yet. */
    record Snapshot(UUID challengeId, String challengeStatus, boolean reservationInProgress) {
        public static Snapshot none() {
            return new Snapshot(null, null, false);
        }
    }

    Snapshot forSourceRound(UUID sourceRoundId);
}
