package com.puzzlerealm.backend.common.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * An achievement a player has unlocked. Rewards and Ocean Quest each own a disjoint set of codes (their own enums);
 * {@code UNIQUE (player_id, code)} guarantees one unlock per player and achievement, even under concurrent events.
 */
@Entity
@Table(name = "player_achievements")
public class PlayerAchievement {
    @Id
    private UUID id;
    @Column(name = "player_id", nullable = false, updatable = false)
    private UUID playerId;
    @Column(nullable = false, length = 40, updatable = false)
    private String code;
    @Column(name = "unlocked_at", nullable = false, updatable = false)
    private Instant unlockedAt;

    protected PlayerAchievement() {
    }

    public PlayerAchievement(UUID playerId, String code, Instant unlockedAt) {
        this.id = UUID.randomUUID();
        this.playerId = playerId;
        this.code = code;
        this.unlockedAt = unlockedAt;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getCode() {
        return code;
    }

    public Instant getUnlockedAt() {
        return unlockedAt;
    }
}
