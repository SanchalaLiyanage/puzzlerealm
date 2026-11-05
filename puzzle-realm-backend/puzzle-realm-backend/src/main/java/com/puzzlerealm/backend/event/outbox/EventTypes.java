package com.puzzlerealm.backend.event.outbox;

/** Stable wire names for outbox rows; consumers match on these, never on Java class names. */
public final class EventTypes {
    private EventTypes() { }
    public static final String ROUND_ACTIVATED = "ROUND_ACTIVATED";
    public static final String WORD_SCRAMBLE_ANSWER_SUBMITTED = "WORD_SCRAMBLE_ANSWER_SUBMITTED";
    public static final String ROUND_SOLVED = "ROUND_SOLVED";
    public static final String ROUND_EXPIRED = "ROUND_EXPIRED";
    public static final String ROUND_FAILED = "ROUND_FAILED";
    public static final String RECOVERY_OFFERED = "RECOVERY_OFFERED";
    public static final String RECOVERY_GRANTED = "RECOVERY_GRANTED";
}
