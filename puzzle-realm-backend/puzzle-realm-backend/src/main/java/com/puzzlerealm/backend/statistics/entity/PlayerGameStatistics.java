package com.puzzlerealm.backend.statistics.entity;

import com.puzzlerealm.backend.game.domain.GameType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

/** Per-player, per-game read model. Only the statistics projector writes to it. */
@Entity
@Table(name = "player_game_statistics", uniqueConstraints = @UniqueConstraint(name = "uk_player_game_statistics", columnNames = {
        "player_id", "game_type" }))
public class PlayerGameStatistics {
    @Id
    private UUID id;
    @Column(name = "player_id", nullable = false)
    private UUID playerId;
    @Enumerated(EnumType.STRING)
    @Column(name = "game_type", nullable = false)
    private GameType gameType;
    @Column(name = "games_played", nullable = false)
    private int gamesPlayed;
    @Column(name = "games_won", nullable = false)
    private int gamesWon;
    @Column(name = "games_lost", nullable = false)
    private int gamesLost;
    @Column(name = "total_score", nullable = false)
    private long totalScore;
    @Column(name = "best_score", nullable = false)
    private int bestScore;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PlayerGameStatistics() {
    }

    public PlayerGameStatistics(UUID playerId, GameType gameType, Instant now) {
        this.id = UUID.randomUUID();
        this.playerId = playerId;
        this.gameType = gameType;
        this.updatedAt = now;
    }

    public void recordWin(int earnedScore, Instant now) {
        gamesPlayed++;
        gamesWon++;
        totalScore += Math.max(0, earnedScore);
        bestScore = Math.max(bestScore, earnedScore);
        updatedAt = now;
    }

    public void recordLoss(Instant now) {
        gamesPlayed++;
        gamesLost++;
        updatedAt = now;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public GameType getGameType() {
        return gameType;
    }

    public int getGamesPlayed() {
        return gamesPlayed;
    }

    public int getGamesWon() {
        return gamesWon;
    }

    public int getGamesLost() {
        return gamesLost;
    }

    public long getTotalScore() {
        return totalScore;
    }

    public int getBestScore() {
        return bestScore;
    }
}
