package com.puzzlerealm.backend.event.model;

import java.time.Instant;
import java.util.UUID;

/** An answer attempt was persisted. Deliberately carries no answer text: events must not leak the puzzle. */
public record WordScrambleAnswerSubmittedEvent(UUID eventId, UUID sessionId, UUID roundId, UUID playerId,
        int attemptNumber, boolean correct, Instant occurredAt) {
}
