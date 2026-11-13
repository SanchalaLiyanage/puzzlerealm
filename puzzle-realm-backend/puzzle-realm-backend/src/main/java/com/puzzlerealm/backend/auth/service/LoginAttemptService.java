package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.auth.repository.UserRepository;
import com.puzzlerealm.backend.event.model.IdentityEvents.AccountLockedEvent;
import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Per-account brute-force defence. The per-IP limiter in {@code AbuseProtectionFilter} cannot stop a
 * distributed attack on one account, so repeated failures also lock that account for a while.
 *
 * <p>Unknown identifiers are ignored on purpose, and callers report a locked account with the same
 * generic "invalid credentials" answer, so none of this reveals whether an account exists.
 */
@Service
public class LoginAttemptService {
    private final UserRepository users;
    private final Clock clock;
    private final ApplicationEventPublisher events;
    private final int maxAttempts;
    private final Duration lockDuration;

    public LoginAttemptService(UserRepository users, Clock clock, ApplicationEventPublisher events,
            @Value("${app.security.lockout.max-attempts:5}") int maxAttempts,
            @Value("${app.security.lockout.duration:PT15M}") Duration lockDuration) {
        this.users = users;
        this.clock = clock;
        this.events = events;
        this.maxAttempts = Math.max(1, maxAttempts);
        this.lockDuration = lockDuration;
    }

    @Transactional(readOnly = true)
    public boolean isLocked(String identifier) {
        return find(identifier).map(u -> u.isLocked(clock.instant())).orElse(false);
    }

    @Transactional
    public void onFailure(String identifier) {
        find(identifier).ifPresent(user -> {
            var now = clock.instant();
            if (user.recordFailedLogin(now, maxAttempts, lockDuration)) {
                events.publishEvent(
                        new AccountLockedEvent(UUID.randomUUID(), user.getId(), user.getLockedUntil(), now));
            }
        });
    }

    @Transactional
    public void onSuccess(UUID userId) {
        users.findById(userId).ifPresent(u -> u.recordSuccessfulLogin(clock.instant()));
    }

    private Optional<User> find(String identifier) {
        String value = identifier.trim().toLowerCase(Locale.ROOT);
        return users.findByEmail(value).or(() -> users.findByUsername(value));
    }
}
