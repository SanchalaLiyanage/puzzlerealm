package com.puzzlerealm.backend.fishrescue.entity;

import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "fish_rescue_attempts",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_fish_rescue_attempt_request",
                columnNames = {"challenge_id", "request_id"}))
public class FishRescueAttempt {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "challenge_id")
    private FishRescueChallenge challenge;

    @Column(name = "request_id")
    private UUID requestId;

    @Column(name = "submitted_fish_count")
    private int submittedFishCount;

    private boolean correct;

    @Enumerated(EnumType.STRING)
    @Column(name = "resulting_status")
    private FishRescueChallengeStatus resultingStatus;

    @Column(name = "recovery_granted")
    private boolean recoveryGranted;

    @Column(name = "new_deadline_at")
    private Instant newDeadlineAt;

    @Column(name = "created_at")
    private Instant createdAt;

    protected FishRescueAttempt() {
    }

    public FishRescueAttempt(
            FishRescueChallenge challenge,
            UUID requestId,
            int submittedFishCount,
            boolean correct,
            FishRescueChallengeStatus resultingStatus,
            boolean recoveryGranted,
            Instant newDeadlineAt,
            Instant createdAt) {
        id = UUID.randomUUID();
        this.challenge = challenge;
        this.requestId = requestId;
        this.submittedFishCount = submittedFishCount;
        this.correct = correct;
        this.resultingStatus = resultingStatus;
        this.recoveryGranted = recoveryGranted;
        this.newDeadlineAt = newDeadlineAt;
        this.createdAt = createdAt;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public int getSubmittedFishCount() {
        return submittedFishCount;
    }

    public boolean isCorrect() {
        return correct;
    }

    public FishRescueChallengeStatus getResultingStatus() {
        return resultingStatus;
    }

    public boolean isRecoveryGranted() {
        return recoveryGranted;
    }

    public Instant getNewDeadlineAt() {
        return newDeadlineAt;
    }
}
