package com.puzzlerealm.backend.rewards.domain;

import java.util.Locale;

/**
 * The reward store catalogue. It is deliberately code, not data: prices and limits are part of the game rules and
 * change through review and release, never through an admin form. {@code limitPerPlayer == 0} means unlimited.
 */
public enum RewardItem {
    EXTRA_TIME("+1 Extra Time", "Get 30 seconds of extra time in any game.", "hourglass", 500, 0),
    EXTRA_LIFE("+1 Life", "Restore one life and keep playing.", "heart", 750, 0),
    HINT_PACK("Hint Pack", "Get 3 hints for puzzle games.", "shield", 1000, 0),
    PREMIUM_BADGE("Premium Badge", "Showcase a special badge on your profile.", "crown", 2000, 1);

    private final String title;
    private final String description;
    private final String icon;
    private final int cost;
    private final int limitPerPlayer;

    RewardItem(String title, String description, String icon, int cost, int limitPerPlayer) {
        this.title = title;
        this.description = description;
        this.icon = icon;
        this.cost = cost;
        this.limitPerPlayer = limitPerPlayer;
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

    public int cost() {
        return cost;
    }

    public int limitPerPlayer() {
        return limitPerPlayer;
    }

    /** Parses a client-supplied code; an unknown value is a bad request ({@link IllegalArgumentException}). */
    public static RewardItem fromCode(String code) {
        if (code == null)
            throw new IllegalArgumentException("Reward code is required");
        return valueOf(code.trim().toUpperCase(Locale.ROOT));
    }
}
