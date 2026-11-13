package com.puzzlerealm.backend.event.model;

import java.time.Instant;
import java.util.UUID;

/** Payloads of the Rewards domain events. They carry facts only; consumers never call back into the rewards module. */
public final class RewardEvents {
    private RewardEvents() {
    }

    public record Redeemed(UUID redemptionId, UUID playerId, String rewardCode, int cost,
            Instant occurredAt) {
    }

    public record AchievementUnlocked(UUID playerId, String code, Instant occurredAt) {
    }
}
