package com.puzzlerealm.backend.game.entity;

import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import jakarta.persistence.*;
import java.time.*;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "game_rounds")
public class GameRound {
    @Id
    private UUID id;
    @Column(name = "game_session_id", nullable = false)
    private UUID gameSessionId;
    @Column(nullable = false)
    private int roundNumber;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GameRoundStatus status;
    private Instant startedAt;
    private Instant deadlineAt;
    private Instant completedAt;
    @Column(nullable = false)
    private int attemptsUsed;
    @Column(nullable = false)
    private boolean recoveryAvailable;
    @Column(nullable = false)
    private boolean recoveryConsumed;
    @Column(nullable = false)
    private int bonusAttempts;
    @Column(nullable = false)
    private boolean attemptsExhausted;
    private Integer baseScore;
    private Integer attemptBonus;
    private Integer timeBonus;
    /** Derived by the database as base + attempt bonus + time bonus; the in-memory value mirrors it for this unit of work. */
    @Column(insertable = false, updatable = false)
    private Integer earnedScore;
    /**
     * Server-side puzzle data (Codebreak secret code, Word Scramble answer). It is only reachable through the puzzle
     * repositories of the owning game and is never copied into a DTO.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "puzzle", columnDefinition = "jsonb")
    private Map<String, Object> puzzle;
    @Version
    private long version;

    protected GameRound() {
    }

    public GameRound(UUID session, int number) {
        id = UUID.randomUUID();
        gameSessionId = session;
        roundNumber = number;
        status = GameRoundStatus.PREPARING;
    }

    /** The raw puzzle document, or {@code null} while the round has none. For the game's puzzle repository only. */
    public Map<String, Object> getPuzzle() {
        return puzzle;
    }

    /** Stores the puzzle once; a round's puzzle never changes afterwards. */
    public void attachPuzzle(Map<String, Object> document) {
        if (puzzle != null)
            throw new IllegalStateException("Puzzle already initialized");
        puzzle = document;
    }

    public void activate(Instant now, Duration duration) {
        transition(GameRoundStatus.ACTIVE);
        startedAt = now;
        deadlineAt = now.plus(duration);
    }

    public void solve(Instant now) {
        transition(GameRoundStatus.SOLVED);
        completedAt = now;
    }

    public void recordScore(int base, int attempts, int time) {
        if (status != GameRoundStatus.ACTIVE || earnedScore != null)
            throw new InvalidGameStateException("Round score cannot be changed");
        baseScore = base;
        attemptBonus = attempts;
        timeBonus = time;
        earnedScore = base + attempts + time;
    }

    public void fail(Instant now) {
        transition(GameRoundStatus.FAILED);
        completedAt = now;
    }

    public void expire(Instant now) {
        transition(GameRoundStatus.EXPIRED);
        completedAt = now;
    }

    public void recordAttempt() {
        if (status != GameRoundStatus.ACTIVE)
            throw new InvalidGameStateException("Round is not active");
        attemptsUsed++;
    }

    public void grantRecoveryEligibility() {
        if (status != GameRoundStatus.EXPIRED)
            throw new InvalidGameStateException("Recovery requires expired round");
        recoveryAvailable = true;
    }

    public void consumeRecoveryEligibility() {
        if (!isRecoveryAvailable())
            throw new InvalidGameStateException("Recovery unavailable");
        recoveryConsumed = true;
    }

    public boolean isRecoveryAvailable() {
        return recoveryAvailable && !recoveryConsumed;
    }

    void resumeAfterRecovery(Instant now, Duration duration) {
        if (status != GameRoundStatus.EXPIRED)
            throw new InvalidGameStateException("Recovery requires an expired round");
        if (duration == null || duration.isZero() || duration.isNegative())
            throw new IllegalArgumentException("Recovery duration must be positive");
        status = GameRoundStatus.ACTIVE;
        deadlineAt = now.plus(duration);
        completedAt = null;
    }

    /** Records that the round ended because guesses ran out, so a recovery should also restore guesses. */
    public void markAttemptsExhausted() {
        attemptsExhausted = true;
    }

    public boolean isAttemptsExhausted() {
        return attemptsExhausted;
    }

    public int getBonusAttempts() {
        return bonusAttempts;
    }

    public void grantBonusAttempts(int extra) {
        if (extra < 0)
            throw new IllegalArgumentException("Bonus attempts must not be negative");
        bonusAttempts += extra;
        attemptsExhausted = false;
    }

    /** Converts an unrecoverable expired round into a failed one. */
    public void failAfterExpiry(Instant now) {
        if (status != GameRoundStatus.EXPIRED)
            throw new InvalidGameStateException("Only an expired round can be failed");
        status = GameRoundStatus.FAILED;
        completedAt = now;
    }

    private void transition(GameRoundStatus target) {
        if (status != GameRoundStatus.PREPARING && status != GameRoundStatus.ACTIVE)
            throw new InvalidGameStateException("Round is terminal");
        if (target == GameRoundStatus.ACTIVE && status != GameRoundStatus.PREPARING)
            throw new InvalidGameStateException("Round cannot activate");
        if (target != GameRoundStatus.ACTIVE && status != GameRoundStatus.ACTIVE)
            throw new InvalidGameStateException("Round is not active");
        status = target;
    }

    public UUID getId() {
        return id;
    }

    public UUID getGameSessionId() {
        return gameSessionId;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public GameRoundStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getDeadlineAt() {
        return deadlineAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public int getAttemptsUsed() {
        return attemptsUsed;
    }

    public int getBaseScore() {
        return baseScore == null ? 0 : baseScore;
    }

    public int getAttemptBonus() {
        return attemptBonus == null ? 0 : attemptBonus;
    }

    public int getTimeBonus() {
        return timeBonus == null ? 0 : timeBonus;
    }

    public int getEarnedScore() {
        return earnedScore == null ? 0 : earnedScore;
    }
}
