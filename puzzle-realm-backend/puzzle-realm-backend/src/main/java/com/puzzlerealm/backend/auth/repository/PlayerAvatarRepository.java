package com.puzzlerealm.backend.auth.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Profile-picture bytes. They sit in {@code players.avatar_*} but are never mapped into the {@code Player} entity, so
 * a profile, leaderboard or login query cannot pull up to 2 MiB of binary data by accident. Only this class reads or
 * writes them, with explicit statements. {@code players.avatar_updated_at} is maintained through the entity and must
 * be set (flushed) before {@link #store} runs, because the table CHECK ties the two together.
 */
@Repository
public class PlayerAvatarRepository {
    public record Avatar(String contentType, int sizeBytes, String sha256, byte[] data) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    public PlayerAvatarRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Avatar> findByUsername(String username) {
        return jdbc.query("""
                SELECT avatar_content_type, avatar_size_bytes, avatar_sha256, avatar_data
                  FROM players WHERE username = :username AND avatar_data IS NOT NULL""",
                new MapSqlParameterSource("username", username),
                (rs, i) -> new Avatar(rs.getString(1), rs.getInt(2), rs.getString(3), rs.getBytes(4))).stream()
                .findFirst();
    }

    public void store(UUID playerId, String contentType, byte[] data, String sha256) {
        jdbc.update("""
                UPDATE players SET avatar_content_type = :type, avatar_size_bytes = :size, avatar_sha256 = :sha,
                       avatar_data = :data WHERE id = :id""",
                new MapSqlParameterSource("id", playerId).addValue("type", contentType)
                        .addValue("size", data.length).addValue("sha", sha256).addValue("data", data));
    }

    public void clear(UUID playerId) {
        jdbc.update("""
                UPDATE players SET avatar_content_type = NULL, avatar_size_bytes = NULL, avatar_sha256 = NULL,
                       avatar_data = NULL WHERE id = :id""", new MapSqlParameterSource("id", playerId));
    }
}
