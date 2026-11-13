package com.puzzlerealm.backend.rewards.entity;

import com.puzzlerealm.backend.rewards.domain.RewardAchievement;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reward_achievement_unlocks")
public class RewardAchievementUnlock {
    @Id
    private UUID id;
    @Column(name = "player_id", nullable = false)
    private UUID playerId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RewardAchievement code;
    @Column(name = "unlocked_at", nullable = false)
    private Instant unlockedAt;

    protected RewardAchievementUnlock() {
    }

    public RewardAchievementUnlock(UUID playerId, RewardAchievement code, Instant unlockedAt) {
        this.id = UUID.randomUUID();
        this.playerId = playerId;
        this.code = code;
        this.unlockedAt = unlockedAt;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public RewardAchievement getCode() {
        return code;
    }

    public Instant getUnlockedAt() {
        return unlockedAt;
    }
}
