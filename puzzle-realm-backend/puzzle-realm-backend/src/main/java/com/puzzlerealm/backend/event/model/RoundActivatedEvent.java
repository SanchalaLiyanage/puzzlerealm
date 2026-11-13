package com.puzzlerealm.backend.event.model;

import java.time.Instant;
import java.util.UUID;

/** Carries game type and difficulty as plain names so the event module has no dependency on the game module. A round moved PREPARING -> ACTIVE and its server-side deadline was persisted. */
public record RoundActivatedEvent(UUID eventId, UUID sessionId, UUID roundId, UUID playerId, String gameType,
        String difficulty, Instant deadlineAt, Instant occurredAt) {
}
