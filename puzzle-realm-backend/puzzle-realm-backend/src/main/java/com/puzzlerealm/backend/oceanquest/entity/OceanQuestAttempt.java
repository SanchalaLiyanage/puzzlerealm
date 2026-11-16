package com.puzzlerealm.backend.oceanquest.entity;

import com.puzzlerealm.backend.common.persistence.Attempt;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** A fish-count answer to an Ocean Quest challenge: an {@code attempts} row with kind OCEAN_QUEST. */
@Entity
@DiscriminatorValue("OCEAN_QUEST")
public class OceanQuestAttempt extends Attempt {
    protected OceanQuestAttempt() {
    }

    public OceanQuestAttempt(UUID challengeId, UUID requestId, int attemptNumber, int submitted, boolean correct,
            Instant now) {
        super(null, challengeId, requestId, attemptNumber, correct, Map.of("fishCount", submitted), now);
    }

    public UUID getChallengeId() {
        return challengeId;
    }

    public int getSubmittedFishCount() {
        return number("fishCount");
    }
}
