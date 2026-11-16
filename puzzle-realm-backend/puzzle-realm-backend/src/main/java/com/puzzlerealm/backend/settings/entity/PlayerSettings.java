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
import org.hibernate.annotations.DynamicUpdate;

/**
 * A player's saved preferences: the settings columns of the player's row in {@code players}. The row always exists
 * (the columns carry the defaults), so this entity is only ever loaded and updated, never inserted. A
 * {@code null} {@link #getUpdatedAt()} means the player has never saved settings. {@link DynamicUpdate} keeps its
 * writes to the settings columns, so it cannot overwrite the profile columns the auth module maintains.
 */
@Entity
@Table(name = "players")
@DynamicUpdate
public class PlayerSettings {
    @Id
    @Column(name = "id")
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
    @Column(name = "settings_updated_at")
    private Instant updatedAt;

    protected PlayerSettings() {
    }

    /** For tests and fixtures only: production rows are created with the player. */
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
