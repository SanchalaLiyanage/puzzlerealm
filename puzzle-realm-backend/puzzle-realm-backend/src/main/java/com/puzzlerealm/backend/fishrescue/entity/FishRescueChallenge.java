package com.puzzlerealm.backend.fishrescue.entity;

import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.persistence.Challenge;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import java.util.UUID;

/**
 * A Fish Rescue recovery puzzle, from the moment it is reserved to the moment it ends. One row per source round holds
 * both phases:
 * <ol>
 * <li><b>Reservation</b> ({@code RESERVED}, {@code PROVIDER_FAILED}): a lease taken before the Fish Game API is
 * called, so two requests cannot both create a puzzle. No image or answer exists yet.</li>
 * <li><b>Challenge</b> ({@code ACTIVE}, then {@code COMPLETED}, {@code FAILED} or {@code EXPIRED}): the issued puzzle.
 * {@link #activate} moves a reservation here.</li>
 * </ol>
 * The expected counts are the server-side answer and are never copied into a DTO.
 */
@Entity
@DiscriminatorValue("FISH_RESCUE")
public class FishRescueChallenge extends Challenge {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false, updatable = false)
    private Player player;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_session_id", nullable = false, updatable = false)
    private GameSession gameSession;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_round_id", nullable = false, updatable = false)
    private GameRound sourceRound;
    @Column(name = "image_url", length = 2048)
    private String imageUrl;
    @Column(name = "expected_fish_count")
    private Integer expectedFishCount;
    @Column(name = "expected_chest_count")
    private Integer expectedChestCount;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FishRescueChallengeStatus status;
    @Column(name = "attempts_used", nullable = false)
    private int attemptsUsed;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "deadline_at")
    private Instant expiresAt;
    @Column(name = "closed_at")
    private Instant completedAt;
    @Column(name = "reward_applied_at")
    private Instant rewardAppliedAt;
    // reservation phase
    @Column(name = "reservation_token")
    private UUID reservationToken;
    @Column(name = "reservation_attempt")
    private Integer reservationAttempt;
    @Column(name = "reservation_updated_at")
    private Instant reservationUpdatedAt;
    @Column(name = "reservation_completed_at")
    private Instant reservationCompletedAt;
    @Column(name = "lease_expires_at")
    private Instant leaseExpiresAt;
    @Column(name = "last_failure_code", length = 64)
    private String lastFailureCode;

    protected FishRescueChallenge() {
    }

    /** An already issued (ACTIVE) challenge, with no reservation phase. */
    public FishRescueChallenge(Player player, GameSession session, GameRound sourceRound, String imageUrl,
            int fish, int chest, Instant createdAt, Instant expiresAt) {
        if (fish < 0 || chest < 0 || expiresAt == null || !expiresAt.isAfter(createdAt))
            throw new IllegalArgumentException("Invalid Fish Rescue challenge");
        id = UUID.randomUUID();
        this.player = player;
        gameSession = session;
        this.sourceRound = sourceRound;
        this.imageUrl = imageUrl;
        expectedFishCount = fish;
        expectedChestCount = chest;
        status = FishRescueChallengeStatus.ACTIVE;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    /** Starts the reservation phase: the caller now holds a lease to call the Fish Game API. */
    public static FishRescueChallenge reserve(Player player, GameSession session, GameRound sourceRound,
            Instant now, Instant lease) {
        FishRescueChallenge row = new FishRescueChallenge();
        row.id = UUID.randomUUID();
        row.player = player;
        row.gameSession = session;
        row.sourceRound = sourceRound;
        row.status = FishRescueChallengeStatus.RESERVED;
        row.reservationToken = UUID.randomUUID();
        row.reservationAttempt = 1;
        row.createdAt = now;
        row.reservationUpdatedAt = now;
        row.leaseExpiresAt = lease;
        return row;
    }

    public void providerFailed(String code, Instant now) {
        if (status != FishRescueChallengeStatus.RESERVED)
            throw new InvalidGameStateException("Reservation is not active");
        status = FishRescueChallengeStatus.PROVIDER_FAILED;
        lastFailureCode = code;
        reservationUpdatedAt = now;
    }

    public void reclaim(Instant now, Instant lease) {
        boolean failed = status == FishRescueChallengeStatus.PROVIDER_FAILED;
        boolean lapsed = status == FishRescueChallengeStatus.RESERVED && !now.isBefore(leaseExpiresAt);
        if (!failed && !lapsed)
            throw new InvalidGameStateException("Reservation cannot be reclaimed");
        status = FishRescueChallengeStatus.RESERVED;
        reservationAttempt++;
        reservationToken = UUID.randomUUID();
        leaseExpiresAt = lease;
        reservationUpdatedAt = now;
        lastFailureCode = null;
    }

    /** Turns a live reservation into the issued challenge. */
    public void activate(String imageUrl, int fish, int chest, Instant now, Instant expiresAt) {
        if (status != FishRescueChallengeStatus.RESERVED)
            throw new InvalidGameStateException("Reservation is not active");
        if (fish < 0 || chest < 0 || expiresAt == null || !expiresAt.isAfter(createdAt))
            throw new IllegalArgumentException("Invalid Fish Rescue challenge");
        this.imageUrl = imageUrl;
        expectedFishCount = fish;
        expectedChestCount = chest;
        this.expiresAt = expiresAt;
        status = FishRescueChallengeStatus.ACTIVE;
        reservationUpdatedAt = now;
        reservationCompletedAt = now;
    }

    public void recordAttempt() {
        attemptsUsed++;
    }

    public void complete(Instant now) {
        transition(FishRescueChallengeStatus.COMPLETED, now);
    }

    public void fail(Instant now) {
        transition(FishRescueChallengeStatus.FAILED, now);
    }

    public void expire(Instant now) {
        transition(FishRescueChallengeStatus.EXPIRED, now);
    }

    public void markRewardApplied(Instant now) {
        if (status != FishRescueChallengeStatus.COMPLETED || rewardAppliedAt != null)
            throw new InvalidGameStateException("Fish Rescue reward cannot be applied");
        rewardAppliedAt = now;
    }

    private void transition(FishRescueChallengeStatus target, Instant now) {
        if (status != FishRescueChallengeStatus.ACTIVE)
            throw new InvalidGameStateException("Fish Rescue challenge is terminal");
        status = target;
        completedAt = now;
    }

    /** False while the row is still only a reservation. */
    public boolean isIssued() {
        return status.isIssued();
    }

    public Player getPlayer() {
        return player;
    }

    public GameSession getGameSession() {
        return gameSession;
    }

    public GameRound getSourceRound() {
        return sourceRound;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public int getExpectedFishCount() {
        return issued(expectedFishCount);
    }

    public int getExpectedChestCount() {
        return issued(expectedChestCount);
    }

    public FishRescueChallengeStatus getStatus() {
        return status;
    }

    public int getAttemptsUsed() {
        return attemptsUsed;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getRewardAppliedAt() {
        return rewardAppliedAt;
    }

    public UUID getReservationToken() {
        return reservationToken;
    }

    public int getReservationAttempt() {
        return reservationAttempt == null ? 0 : reservationAttempt;
    }

    public Instant getLeaseExpiresAt() {
        return leaseExpiresAt;
    }

    public String getLastFailureCode() {
        return lastFailureCode;
    }

    private static int issued(Integer value) {
        if (value == null)
            throw new InvalidGameStateException("Fish Rescue challenge has not been issued yet");
        return value;
    }
}
