package com.puzzlerealm.backend.leaderboard.domain;

import com.puzzlerealm.backend.game.domain.GameType;

/** The games that award leaderboard points. Owned by this module so the board never depends on game internals. */
public enum LeaderboardGame {
    CODEBREAK, WORD_SCRAMBLE, OCEAN_QUEST;

    /** Maps a session's game type; Fish Rescue only grants recovery time, so it awards no points and maps to null. */
    public static LeaderboardGame fromGameType(GameType type) {
        return switch (type) {
            case CODEBREAK -> CODEBREAK;
            case WORD_SCRAMBLE -> WORD_SCRAMBLE;
            case FISH_RESCUE -> null;
        };
    }
}
