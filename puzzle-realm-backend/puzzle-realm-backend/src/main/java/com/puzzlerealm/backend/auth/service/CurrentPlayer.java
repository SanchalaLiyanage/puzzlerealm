package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Single seam between "who is logged in" (account id from the session) and "which player owns this
 * data" (player profile id). Feature modules depend on this one narrow type instead of reaching into
 * the auth repositories, which keeps identity resolution in one place (low coupling) and guarantees
 * the player id is never taken from client input.
 */
@Component
public class CurrentPlayer {
    private final CurrentUserProvider currentUser;
    private final PlayerProfileRepository profiles;

    public CurrentPlayer(CurrentUserProvider currentUser, PlayerProfileRepository profiles) {
        this.currentUser = currentUser;
        this.profiles = profiles;
    }

    /** Player profile id of the authenticated account. */
    public UUID id() {
        return profiles.findByUserId(currentUser.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"))
                .getId();
    }
}
