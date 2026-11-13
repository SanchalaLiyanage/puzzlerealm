package com.puzzlerealm.backend.event.model;

import java.time.Instant;
import java.util.UUID;

public record RoundSolvedEvent(UUID eventId, UUID sessionId, UUID roundId, UUID playerId, int earnedScore,
        Instant occurredAt) {
}
