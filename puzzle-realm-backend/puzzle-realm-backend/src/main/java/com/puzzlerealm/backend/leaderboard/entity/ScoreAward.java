package com.puzzlerealm.backend.leaderboard.entity;

import com.puzzlerealm.backend.leaderboard.domain.LeaderboardGame;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One immutable score award. Only the leaderboard projector writes to it. */
@Entity
@Table(name = "score_awards")
public class ScoreAward {
    @Id
    private UUID id;
    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;
    @Column(name = "player_id", nullable = false)
    private UUID playerId;
    @Enumerated(EnumType.STRING)
    @Column(name = "game_type", nullable = false)
    private LeaderboardGame game;
    @Column(nullable = false)
    private int points;
    @Column(name = "awarded_at", nullable = false)
    private Instant awardedAt;

    protected ScoreAward() {
    }

    public ScoreAward(UUID eventId, UUID playerId, LeaderboardGame game, int points, Instant awardedAt) {
        if (points <= 0)
            throw new IllegalArgumentException("Awarded points must be positive");
        this.id = UUID.randomUUID();
        this.eventId = eventId;
        this.playerId = playerId;
        this.game = game;
        this.points = points;
        this.awardedAt = awardedAt;
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public LeaderboardGame getGame() {
        return game;
    }

    public int getPoints() {
        return points;
    }

    public Instant getAwardedAt() {
        return awardedAt;
    }
}
