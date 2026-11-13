package com.puzzlerealm.backend.oceanquest.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ocean_quest_achievements", uniqueConstraints = @UniqueConstraint(name = "uk_ocean_quest_achievement", columnNames = {
        "player_id", "code" }))
public class OceanQuestAchievementUnlock {
    @Id
    private UUID id;
    @Column(name = "player_id", nullable = false)
    private UUID playerId;
    @Column(nullable = false, length = 40)
    private String code;
    @Column(name = "unlocked_at", nullable = false)
    private Instant unlockedAt;

    protected OceanQuestAchievementUnlock() {
    }

    public OceanQuestAchievementUnlock(UUID playerId, String code, Instant now) {
        this.id = UUID.randomUUID();
        this.playerId = playerId;
        this.code = code;
        this.unlockedAt = now;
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
