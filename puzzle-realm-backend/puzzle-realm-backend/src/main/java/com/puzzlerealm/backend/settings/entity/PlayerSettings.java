package com.puzzlerealm.backend.settings.entity;

import com.puzzlerealm.backend.settings.domain.DifficultyPreference;
import com.puzzlerealm.backend.settings.domain.SettingsValues;
import com.puzzlerealm.backend.settings.domain.TextSize;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A player's saved preferences. The player id is the primary key: there is at most one row per player. */
@Entity
@Table(name = "player_settings")
public class PlayerSettings {
    @Id
    private UUID playerId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private TextSize textSize;
    @Column(nullable = false)
    private boolean reducedMotion;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private DifficultyPreference preferredDifficulty;
    @Column(nullable = false)
    private boolean rewardAlerts;
    @Column(nullable = false)
    private boolean leaderboardAlerts;
    @Column(nullable = false)
    private boolean weeklyDigest;
    @Column(nullable = false)
    private boolean showOnLeaderboard;
    @Column(nullable = false)
    private Instant updatedAt;

    protected PlayerSettings() {
    }

    public PlayerSettings(UUID playerId, SettingsValues values, Instant now) {
        this.playerId = playerId;
        apply(values, now);
    }

    public void apply(SettingsValues v, Instant now) {
        textSize = v.textSize();
        reducedMotion = v.reducedMotion();
        preferredDifficulty = v.preferredDifficulty();
        rewardAlerts = v.rewardAlerts();
        leaderboardAlerts = v.leaderboardAlerts();
        weeklyDigest = v.weeklyDigest();
        showOnLeaderboard = v.showOnLeaderboard();
        updatedAt = now;
    }

    public SettingsValues values() {
        return new SettingsValues(textSize, reducedMotion, preferredDifficulty, rewardAlerts,
                leaderboardAlerts, weeklyDigest, showOnLeaderboard);
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
