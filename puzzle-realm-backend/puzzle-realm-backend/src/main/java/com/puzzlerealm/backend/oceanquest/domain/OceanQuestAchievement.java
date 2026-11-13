package com.puzzlerealm.backend.oceanquest.domain;

/** Achievement catalogue. Unlocking is decided by the event-driven projector, never by the request path. */
public enum OceanQuestAchievement {
    FIRST_CATCH("First Catch", "Count your first school of fish correctly."),
    SHARP_EYE("Sharp Eye", "Solve five challenges in a row."),
    SPEED_SPOTTER("Speed Spotter", "Answer correctly with more than 80% of the clock left."),
    CORAL_PIONEER("Coral Pioneer", "Pass Coral Frontier."),
    TWILIGHT_WALKER("Twilight Walker", "Pass Twilight Current."),
    DEEP_DIVER("Deep Diver", "Pass Abyssal Depths."),
    FLAWLESS_DIVE("Flawless Dive", "Finish any mission without a single miss.");

    private final String title;
    private final String description;

    OceanQuestAchievement(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }
}
