package com.puzzlerealm.backend.fishrescue.entity;

import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fish_rescue_attempts", uniqueConstraints = @UniqueConstraint(name = "uk_fish_rescue_attempt_request", columnNames = {
        "challenge_id", "request_id" }))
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

    public FishRescueAttempt(FishRescueChallenge c, UUID r, int f, boolean ok,
            FishRescueChallengeStatus status, boolean granted, Instant deadline, Instant at) {
        id = UUID.randomUUID();
        challenge = c;
        requestId = r;
        submittedFishCount = f;
        correct = ok;
        resultingStatus = status;
        recoveryGranted = granted;
        newDeadlineAt = deadline;
        createdAt = at;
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
