package com.puzzlerealm.backend.oceanquest.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ocean_quest_attempts", uniqueConstraints = @UniqueConstraint(name = "uk_ocean_quest_attempt_request", columnNames = {
        "challenge_id", "request_id" }))
public class OceanQuestAttempt {
    @Id
    private UUID id;
    @Column(name = "challenge_id", nullable = false)
    private UUID challengeId;
    @Column(name = "request_id", nullable = false)
    private UUID requestId;
    @Column(name = "attempt_number", nullable = false)
    private int attemptNumber;
    @Column(name = "submitted_fish_count", nullable = false)
    private int submittedFishCount;
    @Column(nullable = false)
    private boolean correct;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected OceanQuestAttempt() {
    }

    public OceanQuestAttempt(UUID challengeId, UUID requestId, int attemptNumber, int submitted,
            boolean correct, Instant now) {
        this.id = UUID.randomUUID();
        this.challengeId = challengeId;
        this.requestId = requestId;
        this.attemptNumber = attemptNumber;
        this.submittedFishCount = submitted;
        this.correct = correct;
        this.createdAt = now;
    }

    public UUID getChallengeId() {
        return challengeId;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public int getAttemptNumber() {
        return attemptNumber;
    }

    public int getSubmittedFishCount() {
        return submittedFishCount;
    }

    public boolean isCorrect() {
        return correct;
    }
}
