package com.puzzlerealm.backend.event.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain events for the virtual-identity lifecycle. They never carry credentials, hashes or e-mail
 * addresses, only the opaque account id, so the audit trail cannot leak secrets.
 */
public final class IdentityEvents {
    private IdentityEvents() {
    }

    /** A new account and its player profile were created. */
    public record UserRegisteredEvent(UUID eventId, UUID userId, UUID playerId, Instant occurredAt) {
    }

    /** Credentials were verified and a new session was established. */
    public record UserLoggedInEvent(UUID eventId, UUID userId, Instant occurredAt) {
    }

    /** Too many consecutive failed logins temporarily locked the account. */
    public record AccountLockedEvent(UUID eventId, UUID userId, Instant lockedUntil, Instant occurredAt) {
    }
}
