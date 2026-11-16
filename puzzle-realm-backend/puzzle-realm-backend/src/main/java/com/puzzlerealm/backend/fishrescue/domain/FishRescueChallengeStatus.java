package com.puzzlerealm.backend.fishrescue.domain;

/**
 * Life cycle of a Fish Rescue challenge row. {@code RESERVED} and {@code PROVIDER_FAILED} are the reservation phase,
 * while the Fish Game API is being called and no puzzle exists yet; {@code ACTIVE} onwards is the challenge itself.
 */
public enum FishRescueChallengeStatus {
    RESERVED, PROVIDER_FAILED, ACTIVE, COMPLETED, FAILED, EXPIRED;

    /** True once a puzzle has been issued, i.e. the row is a real challenge rather than a reservation. */
    public boolean isIssued() {
        return this != RESERVED && this != PROVIDER_FAILED;
    }
}
