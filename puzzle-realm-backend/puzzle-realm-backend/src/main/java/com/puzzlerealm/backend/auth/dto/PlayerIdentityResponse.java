package com.puzzlerealm.backend.auth.dto;

import java.util.UUID;

/** {@code avatarUrl} is present only when the player uploaded a picture; otherwise clients render the built-in {@code avatarKey} avatar. */
public record PlayerIdentityResponse(UUID playerId, String username, String displayName, String avatarKey,
        int level, long experiencePoints, String avatarUrl) {
}
