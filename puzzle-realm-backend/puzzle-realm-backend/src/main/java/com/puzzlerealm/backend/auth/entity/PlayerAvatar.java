package com.puzzlerealm.backend.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** The uploaded profile picture of one player (primary key = the owning profile id, so there is at most one). */
@Entity
@Table(name = "player_avatars")
public class PlayerAvatar {
    @Id
    private UUID playerId;
    @Column(nullable = false, length = 32)
    private String contentType;
    @Column(nullable = false)
    private int sizeBytes;
    @Column(nullable = false, length = 64)
    private String sha256;
    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false)
    private byte[] data;
    @Column(nullable = false)
    private Instant updatedAt;

    protected PlayerAvatar() {
    }

    public PlayerAvatar(UUID playerId, String contentType, byte[] data, String sha256, Instant now) {
        this.playerId = playerId;
        replace(contentType, data, sha256, now);
    }

    public void replace(String contentType, byte[] data, String sha256, Instant now) {
        this.contentType = contentType;
        this.data = data;
        this.sizeBytes = data.length;
        this.sha256 = sha256;
        this.updatedAt = now;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getContentType() {
        return contentType;
    }

    public int getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public byte[] getData() {
        return data;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
