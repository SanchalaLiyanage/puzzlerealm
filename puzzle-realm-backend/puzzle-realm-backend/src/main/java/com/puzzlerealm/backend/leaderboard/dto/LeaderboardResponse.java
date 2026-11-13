package com.puzzlerealm.backend.leaderboard.dto;

import com.puzzlerealm.backend.leaderboard.domain.LeaderboardRange;
import java.util.List;

/**
 * One page of a ranking. Only public fields are exposed: no ids, e-mail or username. {@code me} is the
 * authenticated player's position on the whole board (rank null when they have no points in the window).
 */
public record LeaderboardResponse(String game, LeaderboardRange range, int page, int size, long totalPlayers,
        int totalPages,
        List<Entry> entries, Entry topPlayer, Entry me) {
    /** {@code avatarUrl} is present only for players who uploaded a picture (same-origin, cache-busted); otherwise show the built-in avatarKey avatar. */
    public record Entry(Long rank, String displayName, String avatarKey, String avatarUrl, int level,
            long totalPoints, boolean currentPlayer) {
    }
}
