package com.puzzlerealm.backend.event.outbox;

/** Stable wire names for outbox rows; consumers match on these, never on Java class names. */
public final class EventTypes {
    private EventTypes() {
    }

    public static final String GAME_STARTED = "GAME_STARTED";
    public static final String ROUND_ACTIVATED = "ROUND_ACTIVATED";
    public static final String LIFE_LOST = "LIFE_LOST";
    public static final String USER_REGISTERED = "USER_REGISTERED";
    public static final String USER_LOGGED_IN = "USER_LOGGED_IN";
    public static final String ACCOUNT_LOCKED = "ACCOUNT_LOCKED";
    public static final String WORD_SCRAMBLE_ANSWER_SUBMITTED = "WORD_SCRAMBLE_ANSWER_SUBMITTED";
    public static final String ROUND_SOLVED = "ROUND_SOLVED";
    public static final String ROUND_EXPIRED = "ROUND_EXPIRED";
    public static final String ROUND_FAILED = "ROUND_FAILED";
    public static final String RECOVERY_OFFERED = "RECOVERY_OFFERED";
    public static final String RECOVERY_GRANTED = "RECOVERY_GRANTED";
    public static final String OCEAN_QUEST_CHALLENGE_SOLVED = "OCEAN_QUEST_CHALLENGE_SOLVED";
    public static final String OCEAN_QUEST_CHALLENGE_FAILED = "OCEAN_QUEST_CHALLENGE_FAILED";
    public static final String OCEAN_QUEST_CHALLENGE_TIMED_OUT = "OCEAN_QUEST_CHALLENGE_TIMED_OUT";
    public static final String OCEAN_QUEST_MISSION_COMPLETED = "OCEAN_QUEST_MISSION_COMPLETED";
    public static final String OCEAN_QUEST_ACHIEVEMENT_UNLOCKED = "OCEAN_QUEST_ACHIEVEMENT_UNLOCKED";
    public static final String REWARD_REDEEMED = "REWARD_REDEEMED";
    public static final String REWARD_ACHIEVEMENT_UNLOCKED = "REWARD_ACHIEVEMENT_UNLOCKED";
    public static final String SETTINGS_UPDATED = "SETTINGS_UPDATED";
    public static final String PASSWORD_CHANGED = "PASSWORD_CHANGED";
}
