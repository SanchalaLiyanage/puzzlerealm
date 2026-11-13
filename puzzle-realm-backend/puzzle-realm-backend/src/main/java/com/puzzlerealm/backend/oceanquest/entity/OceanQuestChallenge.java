package com.puzzlerealm.backend.oceanquest.entity;

import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.oceanquest.domain.ChallengeStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** One Fish API picture. The expected counts never leave the server until the challenge is closed. */
@Entity
@Table(name = "ocean_quest_challenges")
public class OceanQuestChallenge {
    @Id
    private UUID id;
    @Column(name = "run_id", nullable = false)
    private UUID runId;
    @Column(nullable = false)
    private int position;
    @Column(name = "image_url", nullable = false, length = 2048)
    private String imageUrl;
    @Column(name = "expected_fish_count", nullable = false)
    private int expectedFishCount;
    @Column(name = "expected_chest_count", nullable = false)
    private int expectedChestCount;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChallengeStatus status;
    @Column(name = "attempts_used", nullable = false)
    private int attemptsUsed;
    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts;
    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;
    @Column(name = "deadline_at", nullable = false)
    private Instant deadlineAt;
    @Column(name = "closed_at")
    private Instant closedAt;
    @Column(name = "earned_points", nullable = false)
    private int earnedPoints;

    protected OceanQuestChallenge() {
    }

    public OceanQuestChallenge(UUID runId, int position, String imageUrl, int fish, int chest,
            int maxAttempts, Instant issuedAt, Instant deadlineAt) {
        if (fish < 0 || chest < 0 || !deadlineAt.isAfter(issuedAt))
            throw new IllegalArgumentException("Invalid Ocean Quest challenge");
        this.id = UUID.randomUUID();
        this.runId = runId;
        this.position = position;
        this.imageUrl = imageUrl;
        this.expectedFishCount = fish;
        this.expectedChestCount = chest;
        this.status = ChallengeStatus.ACTIVE;
        this.maxAttempts = maxAttempts;
        this.issuedAt = issuedAt;
        this.deadlineAt = deadlineAt;
    }

    public boolean isActive() {
        return status == ChallengeStatus.ACTIVE;
    }

    public boolean isOverdue(Instant now) {
        return isActive() && !now.isBefore(deadlineAt);
    }

    public int attemptsRemaining() {
        return Math.max(0, maxAttempts - attemptsUsed);
    }

    public void useAttempt() {
        if (!isActive() || attemptsUsed >= maxAttempts)
            throw new InvalidGameStateException("Challenge is not active");
        attemptsUsed++;
    }

    public void close(ChallengeStatus terminal, int points, Instant now) {
        if (!isActive() || terminal == ChallengeStatus.ACTIVE)
            throw new InvalidGameStateException("Challenge is already closed");
        status = terminal;
        earnedPoints = Math.max(0, points);
        closedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRunId() {
        return runId;
    }

    public int getPosition() {
        return position;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public int getExpectedFishCount() {
        return expectedFishCount;
    }

    public ChallengeStatus getStatus() {
        return status;
    }

    public int getAttemptsUsed() {
        return attemptsUsed;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public Instant getDeadlineAt() {
        return deadlineAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public int getEarnedPoints() {
        return earnedPoints;
    }
}
