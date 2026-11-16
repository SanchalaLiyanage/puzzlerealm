package com.puzzlerealm.backend.fishrescue.entity;

import com.puzzlerealm.backend.common.persistence.Attempt;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A fish-count answer to a Fish Rescue challenge: an {@code attempts} row with kind FISH_RESCUE. */
@Entity
@DiscriminatorValue("FISH_RESCUE")
public class FishRescueAttempt extends Attempt {
    protected FishRescueAttempt() {
    }

    /** The attempt number is the challenge's attempts-used counter, so call {@code recordAttempt()} first. */
    public FishRescueAttempt(FishRescueChallenge challenge, UUID requestId, int fishCount, boolean correct,
            FishRescueChallengeStatus resultingStatus, boolean recoveryGranted, Instant newDeadlineAt,
            Instant createdAt) {
        super(null, challenge.getId(), requestId, Math.max(1, challenge.getAttemptsUsed()), correct,
                detail(fishCount, resultingStatus, recoveryGranted, newDeadlineAt), createdAt);
    }

    private static Map<String, Object> detail(int fishCount, FishRescueChallengeStatus status, boolean granted,
            Instant newDeadlineAt) {
        Map<String, Object> detail = new HashMap<>();
        detail.put("fishCount", fishCount);
        detail.put("resultingStatus", status.name());
        detail.put("recoveryGranted", granted);
        detail.put("newDeadlineAt", newDeadlineAt == null ? null : newDeadlineAt.toString());
        return detail;
    }

    public int getSubmittedFishCount() {
        return number("fishCount");
    }

    public FishRescueChallengeStatus getResultingStatus() {
        return FishRescueChallengeStatus.valueOf(text("resultingStatus"));
    }

    public boolean isRecoveryGranted() {
        return Boolean.TRUE.equals(detail.get("recoveryGranted"));
    }

    public Instant getNewDeadlineAt() {
        String value = text("newDeadlineAt");
        return value == null ? null : Instant.parse(value);
    }
}
