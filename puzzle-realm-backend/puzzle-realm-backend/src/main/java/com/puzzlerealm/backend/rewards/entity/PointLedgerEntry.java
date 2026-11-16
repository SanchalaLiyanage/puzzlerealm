package com.puzzlerealm.backend.rewards.entity;

import com.puzzlerealm.backend.rewards.domain.LedgerEntryType;
import com.puzzlerealm.backend.rewards.domain.RewardItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * One immutable movement of points: the single source for the player's balance, the rewards they bought and the
 * leaderboard.
 * <ul>
 * <li>{@code EARN}: points a game awarded. {@code source} is the game; {@code eventId} is the outbox event that
 * caused it, which is unique so one delivery can credit at most once.</li>
 * <li>{@code SPEND}: a reward redemption. {@code source} is {@code REDEMPTION} and {@code rewardCode} names the
 * {@link RewardItem} bought; {@code points} is its price when bought.</li>
 * </ul>
 * The balance and every ranking are derived with {@code SUM(points)}, never stored.
 */
@Entity
@Table(name = "point_ledger")
public class PointLedgerEntry {
    public static final String REDEMPTION_SOURCE = "REDEMPTION";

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
    @Column(name = "reward_code")
    private String rewardCode;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected PointLedgerEntry() {
    }

    private PointLedgerEntry(UUID playerId, LedgerEntryType type, int points, String source, UUID eventId,
            String rewardCode, Instant occurredAt) {
        if (points <= 0)
            throw new IllegalArgumentException("Ledger points must be positive");
        this.id = UUID.randomUUID();
        this.playerId = playerId;
        this.type = type;
        this.points = points;
        this.source = source;
        this.eventId = eventId;
        this.rewardCode = rewardCode;
        this.occurredAt = occurredAt;
    }

    public static PointLedgerEntry earned(UUID eventId, UUID playerId, String source, int points,
            Instant occurredAt) {
        if (eventId == null)
            throw new IllegalArgumentException("An earned entry needs the event that caused it");
        return new PointLedgerEntry(playerId, LedgerEntryType.EARN, points, source, eventId, null, occurredAt);
    }

    public static PointLedgerEntry redeemed(UUID playerId, RewardItem item, Instant occurredAt) {
        return new PointLedgerEntry(playerId, LedgerEntryType.SPEND, item.cost(), REDEMPTION_SOURCE, null,
                item.name(), occurredAt);
    }

    public UUID getId() {
        return id;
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

    public UUID getEventId() {
        return eventId;
    }

    /** The {@link RewardItem} name for a SPEND entry, otherwise {@code null}. */
    public String getRewardCode() {
        return rewardCode;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
