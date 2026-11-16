package com.puzzlerealm.backend.statistics.entity;

import com.puzzlerealm.backend.game.domain.GameType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/**
 * A player's results in one game, derived from finished rounds ({@code SOLVED} = won, {@code FAILED} = lost). It maps
 * the {@code player_game_statistics} view, so the numbers can never drift from the rounds they summarise and no event
 * consumer has to maintain them. Read-only.
 */
@Entity
@Immutable
@Table(name = "player_game_statistics")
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
    /** When the player's most recent round in this game ended. */
    @Column(name = "updated_at")
    private Instant updatedAt;

    protected PlayerGameStatistics() {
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

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
