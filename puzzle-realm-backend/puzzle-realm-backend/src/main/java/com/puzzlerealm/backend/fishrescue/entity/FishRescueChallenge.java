package com.puzzlerealm.backend.fishrescue.entity;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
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
        name = "fish_rescue_challenges",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_fish_rescue_challenges_source_round",
                columnNames = "source_round_id"))
public class FishRescueChallenge {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private PlayerProfile player;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_session_id", nullable = false)
    private GameSession gameSession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_round_id", nullable = false)
    private GameRound sourceRound;

    @Column(name = "image_url", nullable = false, length = 2048)
    private String imageUrl;

    @Column(name = "expected_fish_count", nullable = false)
    private int expectedFishCount;

    @Column(name = "expected_chest_count", nullable = false)
    private int expectedChestCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FishRescueChallengeStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    private Instant completedAt;
    private Instant rewardAppliedAt;

    protected FishRescueChallenge() {
    }

    public FishRescueChallenge(
            PlayerProfile player,
            GameSession session,
            GameRound sourceRound,
            String imageUrl,
            int fish,
            int chest,
            Instant createdAt,
            Instant expiresAt) {
        if (fish < 0 || chest < 0 || expiresAt == null || !expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("Invalid Fish Rescue challenge");
        }
        id = UUID.randomUUID();
        this.player = player;
        gameSession = session;
        this.sourceRound = sourceRound;
        this.imageUrl = imageUrl;
        expectedFishCount = fish;
        expectedChestCount = chest;
        status = FishRescueChallengeStatus.ACTIVE;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public void complete(Instant now) {
        transition(FishRescueChallengeStatus.COMPLETED, now);
    }

    public void fail(Instant now) {
        transition(FishRescueChallengeStatus.FAILED, now);
    }

    public void expire(Instant now) {
        transition(FishRescueChallengeStatus.EXPIRED, now);
    }

    public void markRewardApplied(Instant now) {
        if (status != FishRescueChallengeStatus.COMPLETED || rewardAppliedAt != null) {
            throw new InvalidGameStateException("Fish Rescue reward cannot be applied");
        }
        rewardAppliedAt = now;
    }

    private void transition(FishRescueChallengeStatus target, Instant now) {
        if (status != FishRescueChallengeStatus.ACTIVE) {
            throw new InvalidGameStateException("Fish Rescue challenge is terminal");
        }
        status = target;
        completedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public PlayerProfile getPlayer() {
        return player;
    }

    public GameSession getGameSession() {
        return gameSession;
    }

    public GameRound getSourceRound() {
        return sourceRound;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public int getExpectedFishCount() {
        return expectedFishCount;
    }

    public int getExpectedChestCount() {
        return expectedChestCount;
    }

    public FishRescueChallengeStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getRewardAppliedAt() {
        return rewardAppliedAt;
    }
}
