package com.puzzlerealm.backend.rewards.entity;

import com.puzzlerealm.backend.rewards.domain.LedgerEntryType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One immutable movement of reward points. */
@Entity
@Table(name = "reward_ledger_entries")
public class RewardLedgerEntry {
    @Id
    private UUID id;
    @Column(name = "player_id", nullable = false)
    private UUID playerId;
    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false)
    private LedgerEntryType type;
    @Column(nullable = false)
    private int points;
    @Column(nullable = false)
    private String source;
    @Column(name = "event_id", unique = true)
    private UUID eventId;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected RewardLedgerEntry() {
    }

    private RewardLedgerEntry(UUID playerId, LedgerEntryType type, int points, String source, UUID eventId,
            Instant occurredAt) {
        if (points <= 0)
            throw new IllegalArgumentException("Ledger points must be positive");
        this.id = UUID.randomUUID();
        this.playerId = playerId;
        this.type = type;
        this.points = points;
        this.source = source;
        this.eventId = eventId;
        this.occurredAt = occurredAt;
    }

    public static RewardLedgerEntry earned(UUID eventId, UUID playerId, String source, int points,
            Instant occurredAt) {
        return new RewardLedgerEntry(playerId, LedgerEntryType.EARN, points, source, eventId, occurredAt);
    }

    public static RewardLedgerEntry spent(UUID playerId, String source, int points, Instant occurredAt) {
        return new RewardLedgerEntry(playerId, LedgerEntryType.SPEND, points, source, null, occurredAt);
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public LedgerEntryType getType() {
        return type;
    }

    public int getPoints() {
        return points;
    }

    public String getSource() {
        return source;
    }
}
