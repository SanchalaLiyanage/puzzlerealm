package com.puzzlerealm.backend.event.model;

import java.time.Instant;
import java.util.UUID;

/** A player created a new game session. */
public record GameStartedEvent(UUID eventId, UUID sessionId, UUID playerId, Instant occurredAt) {
}
