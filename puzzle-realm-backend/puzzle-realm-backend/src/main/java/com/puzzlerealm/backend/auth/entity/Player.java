package com.puzzlerealm.backend.auth.entity;

import com.puzzlerealm.backend.auth.domain.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.DynamicUpdate;

/**
 * A player: the login account (credentials, role, lockout) and the in-game persona (display name, avatar, level) in
 * one row of {@code players}.
 *
 * <p>
 * Two identifiers are kept on purpose. {@link #getId()} is the player id every game table references.
 * {@link #getUserId()} is the account id the session principal and {@code AuthResponse.userId} carry.
 *
 * <p>
 * Settings ({@code PlayerSettings}) and the avatar bytes ({@code PlayerAvatarRepository}) live in other columns of the
 * same row but are deliberately not mapped here, so loading a player never drags a picture along and the settings
 * module does not depend on auth. {@link DynamicUpdate} makes each entity write only the columns it changed, so the
 * entities that share the row cannot overwrite one another.
 */
@Entity
@Table(name = "players")
@DynamicUpdate
public class Player {
    private static final Set<String> AVATARS = Set.of("default", "coral", "ocean", "star");
    private static final long XP_PER_LEVEL = 500;

    @Id
    private UUID id;
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;
    @Column(nullable = false, length = 254)
    private String email;
    @Column(nullable = false, length = 32)
    private String username;
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;
    @Column(nullable = false)
    private boolean enabled;
    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;
    @Column(name = "locked_until")
    private Instant lockedUntil;
    @Column(nullable = false, length = 32)
    private String displayName;
    @Column(nullable = false, length = 32)
    private String avatarKey;
    @Column(nullable = false)
    private int level;
    @Column(nullable = false)
    private long experiencePoints;
    @Column
    private Instant avatarUpdatedAt;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant updatedAt;

    protected Player() {
    }

    public Player(String email, String username, String passwordHash, Instant now) {
        id = UUID.randomUUID();
        userId = UUID.randomUUID();
        this.email = email;
        this.username = username;
        this.passwordHash = passwordHash;
        role = Role.PLAYER;
        enabled = true;
        displayName = username;
        avatarKey = "default";
        level = 1;
        experiencePoints = 0;
        createdAt = now;
        updatedAt = now;
    }

    // ---- account ---------------------------------------------------------------------------------------------

    public void changePasswordHash(String newHash, Instant now) {
        this.passwordHash = newHash;
        this.updatedAt = now;
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    public boolean recordFailedLogin(Instant now, int maxAttempts, Duration lockFor) {
        if (lockedUntil != null && !now.isBefore(lockedUntil)) {
            failedLoginAttempts = 0;
            lockedUntil = null;
        }
        failedLoginAttempts++;
        if (failedLoginAttempts >= maxAttempts) {
            lockedUntil = now.plus(lockFor);
            failedLoginAttempts = 0;
            updatedAt = now;
            return true;
        }
        return false;
    }

    public void recordSuccessfulLogin(Instant now) {
        if (failedLoginAttempts != 0 || lockedUntil != null) {
            failedLoginAttempts = 0;
            lockedUntil = null;
            updatedAt = now;
        }
    }

    // ---- profile ---------------------------------------------------------------------------------------------

    public void markAvatarUploaded(Instant now) {
        avatarUpdatedAt = now;
        updatedAt = now;
    }

    public void clearUploadedAvatar(Instant now) {
        avatarUpdatedAt = null;
        updatedAt = now;
    }

    public void updateIdentity(String displayName, String avatarKey, Instant now) {
        if (!AVATARS.contains(avatarKey))
            throw new IllegalArgumentException("Unsupported avatar key");
        this.displayName = displayName;
        this.avatarKey = avatarKey;
        updatedAt = now;
    }

    public void awardExperience(long points, Instant now) {
        if (points <= 0)
            return;
        experiencePoints += points;
        level = (int) (experiencePoints / XP_PER_LEVEL) + 1;
        updatedAt = now;
    }

    // ---- accessors -------------------------------------------------------------------------------------------

    /** The player id referenced by every game table. */
    public UUID getId() {
        return id;
    }

    /** The account id carried by the session and returned to the client as {@code userId}. */
    public UUID getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getAvatarKey() {
        return avatarKey;
    }

    public int getLevel() {
        return level;
    }

    public long getExperiencePoints() {
        return experiencePoints;
    }

    public Instant getAvatarUpdatedAt() {
        return avatarUpdatedAt;
    }
}
