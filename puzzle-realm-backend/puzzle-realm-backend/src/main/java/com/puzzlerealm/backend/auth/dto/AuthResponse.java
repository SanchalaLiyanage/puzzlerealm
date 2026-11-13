package com.puzzlerealm.backend.auth.dto;

import com.puzzlerealm.backend.auth.domain.Role;
import java.util.UUID;

public record AuthResponse(UUID userId, String username, String email, UUID playerId, String displayName,
        Role role) {
}
