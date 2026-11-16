package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.dto.*;
import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.auth.repository.PlayerRepository;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerIdentityServiceImpl implements PlayerIdentityService {
    private final PlayerRepository players;
    private final CurrentUserProvider current;
    private final Clock clock;

    public PlayerIdentityServiceImpl(PlayerRepository players, CurrentUserProvider current,
            Clock clock) {
        this.players = players;
        this.current = current;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PlayerIdentityResponse me() {
        return response(find(current.userId()));
    }

    @Transactional
    public PlayerIdentityResponse update(UpdatePlayerProfileRequest r) {
        Player p = find(current.userId());
        p.updateIdentity(r.displayName().trim(), r.avatarKey(), clock.instant());
        return response(p);
    }

    @Transactional(readOnly = true)
    public PlayerIdentityResponse publicProfile(String username) {
        return response(players.findByUsername(username.toLowerCase(java.util.Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("Player was not found")));
    }

    private Player find(java.util.UUID id) {
        return players.findByUserId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"));
    }

    private PlayerIdentityResponse response(Player p) {
        return toResponse(p);
    }

    /** Shared with the avatar service. The picture URL carries the upload time as a cache-busting version. */
    static PlayerIdentityResponse toResponse(Player p) {
        String url = p.getAvatarUpdatedAt() == null ? null
                : "/api/v1/players/" + p.getUsername() + "/avatar?v="
                        + p.getAvatarUpdatedAt().toEpochMilli();
        return new PlayerIdentityResponse(p.getId(), p.getUsername(), p.getDisplayName(),
                p.getAvatarKey(), p.getLevel(), p.getExperiencePoints(), url);
    }
}
