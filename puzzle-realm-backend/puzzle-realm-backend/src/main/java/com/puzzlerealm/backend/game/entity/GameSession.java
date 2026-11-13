package com.puzzlerealm.backend.game.entity;

import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.domain.GameType;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "game_sessions", indexes = @Index(name = "idx_game_sessions_player_status", columnList = "player_id,status"))
public class GameSession {
    @Id
    private UUID id;
    @Column(name = "player_id", nullable = false)
    private UUID playerId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GameType gameType;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GameSessionStatus status;
    @Column(nullable = false)
    private int remainingLives;
    @Column(nullable = false)
    private int score;
    @Column(nullable = false)
    private Instant startedAt;
    @Column(nullable = false)
    private Instant deadline;
    @Column(nullable = false)
    private int recoveryCount;
    @Column(name = "recovery_source_round_id")
    private UUID recoverySourceRoundId;
    @Version
    private long version;

    protected GameSession() {
    }

    public GameSession(UUID playerId, GameType gameType, Difficulty difficulty, Instant now,
            Instant deadline) {
        this.id = UUID.randomUUID();
        this.playerId = playerId;
        this.gameType = gameType;
        this.difficulty = difficulty;
        this.status = GameSessionStatus.ACTIVE;
        this.remainingLives = 3;
        this.startedAt = now;
        this.deadline = deadline;
    }

    public void awardScore(int points) {
        ensureActive();
        score += points;
    }

    public void loseLife() {
        ensureActive();
        if (--remainingLives == 0)
            status = GameSessionStatus.COMPLETED;
    }

    public void recoveryPending() {
        if (remainingLives <= 0)
            status = GameSessionStatus.FAILED;
        else
            status = GameSessionStatus.RECOVERY_PENDING;
    }

    /** Offering Fish Rescue is not consumption; a future successful recovery may consume the allowance. */
    public void offerRecovery(UUID sourceRoundId) {
        ensureActive();
        recoverySourceRoundId = sourceRoundId;
        status = GameSessionStatus.RECOVERY_PENDING;
    }

    void resumeAfterRecovery(UUID sourceRoundId) {
        if (status != GameSessionStatus.RECOVERY_PENDING || recoverySourceRoundId == null
                || !recoverySourceRoundId.equals(sourceRoundId))
            throw new InvalidGameStateException("Recovery cannot resume this session");
        status = GameSessionStatus.ACTIVE;
    }

    void consumeRecovery() {
        recoveryCount++;
    }

    public void failSession() {
        status = GameSessionStatus.FAILED;
    }

    public void complete() {
        ensureActive();
        status = GameSessionStatus.COMPLETED;
    }

    public void abandon() {
        ensureActive();
        status = GameSessionStatus.ABANDONED;
    }

    public void expireIfDue(Instant now) {
        if (status == GameSessionStatus.ACTIVE && !deadline.isAfter(now))
            status = GameSessionStatus.RECOVERY_PENDING;
    }

    private void ensureActive() {
        if (status != GameSessionStatus.ACTIVE)
            throw new InvalidGameStateException("Game session is no longer active");
    }

    public UUID getId() {
        return id;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public GameType getGameType() {
        return gameType;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public GameSessionStatus getStatus() {
        return status;
    }

    public int getRemainingLives() {
        return remainingLives;
    }

    public int getScore() {
        return score;
    }

    public int getRecoveryCount() {
        return recoveryCount;
    }

    public UUID getRecoverySourceRoundId() {
        return recoverySourceRoundId;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getDeadline() {
        return deadline;
    }
}
