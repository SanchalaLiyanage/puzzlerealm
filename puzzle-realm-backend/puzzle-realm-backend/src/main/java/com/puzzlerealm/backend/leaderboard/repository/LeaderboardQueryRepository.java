package com.puzzlerealm.backend.leaderboard.repository;

import com.puzzlerealm.backend.leaderboard.domain.LeaderboardGame;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Read side of the leaderboard. Ranking is computed in one place so the page, the top player and the caller's own
 * position can never disagree. Order: most points, then whoever reached that total first (earliest latest award),
 * then player id as a final stable tie-break, so every player has a unique, repeatable rank.
 */
@Repository
public class LeaderboardQueryRepository {
    /** {@code username} and {@code avatarUpdatedAt} only build the picture URL; the username is never serialised on its own. */
    public record Row(long rank, UUID playerId, String displayName, String avatarKey, String username,
            Instant avatarUpdatedAt, int level, long totalPoints) {
    }

    private static final String BOARD_SOURCES = java.util.Arrays.stream(LeaderboardGame.values())
            .map(g -> "'" + g.name() + "'").collect(java.util.stream.Collectors.joining(","));

    private final NamedParameterJdbcTemplate jdbc;

    public LeaderboardQueryRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Row> page(LeaderboardGame game, Instant since, int limit, long offset) {
        MapSqlParameterSource params = params(game, since).addValue("limit", limit).addValue("offset",
                offset);
        return jdbc.query(
                ranked(game, since) + " SELECT * FROM board ORDER BY board_rank LIMIT :limit OFFSET :offset",
                params, (rs, i) -> map(rs));
    }

    public Optional<Row> forPlayer(LeaderboardGame game, Instant since, UUID playerId) {
        MapSqlParameterSource params = params(game, since).addValue("playerId", playerId);
        return jdbc.query(ranked(game, since) + " SELECT * FROM board WHERE player_id = :playerId", params,
                (rs, i) -> map(rs)).stream().findFirst();
    }

    public long countPlayers(LeaderboardGame game, Instant since) {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(DISTINCT a.player_id) FROM point_ledger a WHERE " + where(game, since),
                params(game, since), Long.class);
        return count == null ? 0 : count;
    }

    private static String ranked(LeaderboardGame game, Instant since) {
        return "WITH totals AS (SELECT a.player_id, SUM(a.points) AS total_points, MAX(a.occurred_at) AS last_awarded_at FROM point_ledger a WHERE "
                + where(game, since)
                + " GROUP BY a.player_id), board AS (SELECT ROW_NUMBER() OVER (ORDER BY t.total_points DESC, t.last_awarded_at ASC, t.player_id ASC) AS board_rank,"
                + " t.player_id, p.display_name, p.avatar_key, p.avatar_updated_at, p.username, p.level, t.total_points FROM totals t JOIN players p ON p.id = t.player_id)";
    }

    private static String where(LeaderboardGame game, Instant since) {
        // Boards rank EARN entries of the games that award leaderboard points (Fish Rescue grants recovery time, not points).
        // Players who opted out in Settings never appear on any board; the partial index on players makes that anti-join cheap.
        StringBuilder sql = new StringBuilder("a.entry_type = 'EARN' AND a.source IN (" + BOARD_SOURCES + ")"
                + " AND NOT EXISTS (SELECT 1 FROM players s WHERE s.id = a.player_id AND s.show_on_leaderboard = FALSE)");
        if (game != null)
            sql.append(" AND a.source = :game");
        if (since != null)
            sql.append(" AND a.occurred_at >= :since");
        return sql.toString();
    }

    private static MapSqlParameterSource params(LeaderboardGame game, Instant since) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (game != null)
            params.addValue("game", game.name());
        if (since != null)
            params.addValue("since", Timestamp.from(since));
        return params;
    }

    private static Row map(ResultSet rs) throws SQLException {
        Timestamp avatarUpdatedAt = rs.getTimestamp("avatar_updated_at");
        return new Row(rs.getLong("board_rank"), rs.getObject("player_id", UUID.class),
                rs.getString("display_name"), rs.getString("avatar_key"),
                rs.getString("username"), avatarUpdatedAt == null ? null : avatarUpdatedAt.toInstant(),
                rs.getInt("level"), rs.getLong("total_points"));
    }
}
