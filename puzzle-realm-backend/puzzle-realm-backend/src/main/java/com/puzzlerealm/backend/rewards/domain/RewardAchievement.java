package com.puzzlerealm.backend.rewards.domain;

import java.util.function.ToLongFunction;

/** Achievements are pure rules over {@link PlayerRewardStats}: progress is a number, unlocked once it reaches the target. */
public enum RewardAchievement {
    FIRST_WIN("First Win", "Solve your first puzzle.", "trophy", 1, PlayerRewardStats::winCount),
    TEN_WINS("Ten Wins", "Solve ten puzzles.", "flame", 10, PlayerRewardStats::winCount),
    RISING_STAR("Rising Star", "Earn 1,000 points in total.", "star", 1_000,
            PlayerRewardStats::lifetimePoints),
    PUZZLE_MASTER("Puzzle Master", "Earn 5,000 points in total.", "crown", 5_000,
            PlayerRewardStats::lifetimePoints),
    OCEAN_EXPLORER("Ocean Explorer", "Solve a challenge in Ocean Quest.", "waves", 1,
            PlayerRewardStats::oceanQuestWins),
    TREASURE_HUNTER("Treasure Hunter", "Redeem your first reward.", "gift", 1,
            PlayerRewardStats::redemptions);

    private final String title;
    private final String description;
    private final String icon;
    private final long target;
    private final ToLongFunction<PlayerRewardStats> metric;

    RewardAchievement(String title, String description, String icon, long target,
            ToLongFunction<PlayerRewardStats> metric) {
        this.title = title;
        this.description = description;
        this.icon = icon;
        this.target = target;
        this.metric = metric;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public String icon() {
        return icon;
    }

    public long target() {
        return target;
    }

    public long progress(PlayerRewardStats stats) {
        return Math.min(target, metric.applyAsLong(stats));
    }

    public boolean reachedBy(PlayerRewardStats stats) {
        return metric.applyAsLong(stats) >= target;
    }
}
