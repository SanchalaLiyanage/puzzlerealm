package com.puzzlerealm.backend.settings.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Immutable snapshot of every preference. Keeping it a value object (not the JPA entity) lets the defaults and the
 * change detection be unit-tested without a database.
 */
public record SettingsValues(
        TextSize textSize,
        boolean reducedMotion,
        DifficultyPreference preferredDifficulty,
        boolean rewardAlerts,
        boolean leaderboardAlerts,
        boolean weeklyDigest,
        boolean showOnLeaderboard) {

    /** What a player gets before they save anything. Privacy defaults to visible because ranking is the point of the game. */
    public static SettingsValues defaults() {
        return new SettingsValues(TextSize.MEDIUM, false, DifficultyPreference.EASY, true, true, false, true);
    }

    /** Names of the groups that differ, e.g. {@code ["appearance","privacy"]}. Used for the audit event; never contains values. */
    public List<String> changedSections(SettingsValues other) {
        List<String> changed = new ArrayList<>();
        if (textSize != other.textSize || reducedMotion != other.reducedMotion)
            changed.add("appearance");
        if (preferredDifficulty != other.preferredDifficulty)
            changed.add("gameplay");
        if (rewardAlerts != other.rewardAlerts || leaderboardAlerts != other.leaderboardAlerts
                || weeklyDigest != other.weeklyDigest)
            changed.add("notifications");
        if (showOnLeaderboard != other.showOnLeaderboard)
            changed.add("privacy");
        return changed;
    }
}
