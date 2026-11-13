package com.puzzlerealm.backend.rewards.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Wire contracts of the Rewards API. Entities never leave the service layer. */
public final class RewardsDtos {
    private RewardsDtos() {
    }

    /** Everything the Rewards page needs in one round trip, so the tabs can never disagree with each other. */
    public record RewardsOverview(Summary summary, List<CatalogItem> catalog, List<Redemption> redemptions,
            List<Achievement> achievements) {
    }

    public record Summary(long availablePoints, long lifetimePoints, int rewardsClaimed,
            int achievementsUnlocked, int achievementsTotal, NextReward nextReward) {
    }

    /** The cheapest reward the player cannot afford yet; {@code target} is that price, the denominator of the progress ring. */
    public record NextReward(String code, String name, int cost, long pointsNeeded) {
    }

    public record CatalogItem(String code, String name, String description, String icon, int cost,
            boolean affordable, boolean limitReached, int owned) {
    }

    public record Redemption(UUID id, String code, String name, String icon, int cost, Instant redeemedAt) {
    }

    public record Achievement(String code, String title, String description, String icon, boolean unlocked,
            Instant unlockedAt, long progress, long target) {
    }

    public record RedeemRequest(@NotBlank @Size(max = 32) String rewardCode) {
    }
}
