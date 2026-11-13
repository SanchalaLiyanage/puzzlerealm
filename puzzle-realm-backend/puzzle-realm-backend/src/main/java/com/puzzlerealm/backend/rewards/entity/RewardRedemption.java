package com.puzzlerealm.backend.rewards.entity;

import com.puzzlerealm.backend.rewards.domain.RewardItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A reward a player bought. The price paid is stored so later catalogue changes never rewrite history. */
@Entity
@Table(name = "reward_redemptions")
public class RewardRedemption {
    @Id
    private UUID id;
    @Column(name = "player_id", nullable = false)
    private UUID playerId;
    @Enumerated(EnumType.STRING)
    @Column(name = "reward_code", nullable = false)
    private RewardItem item;
    @Column(nullable = false)
    private int cost;
    @Column(name = "redeemed_at", nullable = false)
    private Instant redeemedAt;

    protected RewardRedemption() {
    }

    public RewardRedemption(UUID playerId, RewardItem item, Instant redeemedAt) {
        this.id = UUID.randomUUID();
        this.playerId = playerId;
        this.item = item;
        this.cost = item.cost();
        this.redeemedAt = redeemedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public RewardItem getItem() {
        return item;
    }

    public int getCost() {
        return cost;
    }

    public Instant getRedeemedAt() {
        return redeemedAt;
    }
}
