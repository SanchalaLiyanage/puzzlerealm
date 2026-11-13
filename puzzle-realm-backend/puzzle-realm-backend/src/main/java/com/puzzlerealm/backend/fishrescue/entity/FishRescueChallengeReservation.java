package com.puzzlerealm.backend.fishrescue.entity;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueReservationStatus;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fish_rescue_challenge_reservations", uniqueConstraints = {
        @UniqueConstraint(name = "uk_fish_rescue_reservation_source_round", columnNames = "source_round_id"),
        @UniqueConstraint(name = "uk_fish_rescue_reservation_token", columnNames = "reservation_token") })
public class FishRescueChallengeReservation {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_session_id", nullable = false)
    private GameSession gameSession;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_round_id", nullable = false)
    private GameRound sourceRound;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private PlayerProfile player;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FishRescueReservationStatus status;
    @Column(name = "reservation_token", nullable = false)
    private UUID reservationToken;
    @Column(name = "attempt_number", nullable = false)
    private int attemptNumber;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @Column(name = "lease_expires_at", nullable = false)
    private Instant leaseExpiresAt;
    @Column(name = "completed_at")
    private Instant completedAt;
    @Column(name = "last_failure_code", length = 64)
    private String lastFailureCode;

    protected FishRescueChallengeReservation() {
    }

    public FishRescueChallengeReservation(GameSession session, GameRound round, PlayerProfile player,
            Instant now, Instant lease) {
        id = UUID.randomUUID();
        gameSession = session;
        sourceRound = round;
        this.player = player;
        status = FishRescueReservationStatus.RESERVED;
        reservationToken = UUID.randomUUID();
        attemptNumber = 1;
        createdAt = now;
        updatedAt = now;
        leaseExpiresAt = lease;
    }

    public void providerFailed(String code, Instant now) {
        if (status != FishRescueReservationStatus.RESERVED)
            throw new InvalidGameStateException("Reservation is not active");
        status = FishRescueReservationStatus.PROVIDER_FAILED;
        lastFailureCode = code;
        updatedAt = now;
    }

    public void reclaim(Instant now, Instant lease) {
        if (status != FishRescueReservationStatus.PROVIDER_FAILED
                && (status != FishRescueReservationStatus.RESERVED || now.isBefore(leaseExpiresAt)))
            throw new InvalidGameStateException("Reservation cannot be reclaimed");
        status = FishRescueReservationStatus.RESERVED;
        attemptNumber++;
        reservationToken = UUID.randomUUID();
        leaseExpiresAt = lease;
        updatedAt = now;
        lastFailureCode = null;
    }

    public void complete(Instant now) {
        if (status != FishRescueReservationStatus.RESERVED)
            throw new InvalidGameStateException("Reservation is not active");
        status = FishRescueReservationStatus.COMPLETED;
        completedAt = now;
        updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public GameSession getGameSession() {
        return gameSession;
    }

    public GameRound getSourceRound() {
        return sourceRound;
    }

    public PlayerProfile getPlayer() {
        return player;
    }

    public UUID getReservationToken() {
        return reservationToken;
    }

    public int getAttemptNumber() {
        return attemptNumber;
    }

    public FishRescueReservationStatus getStatus() {
        return status;
    }

    public Instant getLeaseExpiresAt() {
        return leaseExpiresAt;
    }

    public String getLastFailureCode() {
        return lastFailureCode;
    }
}
