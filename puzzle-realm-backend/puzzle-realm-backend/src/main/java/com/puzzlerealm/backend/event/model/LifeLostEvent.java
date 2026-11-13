package com.puzzlerealm.backend.event.model;

import java.time.Instant;
import java.util.UUID;

public record LifeLostEvent(UUID eventId, UUID sessionId, UUID roundId, UUID playerId, Instant occurredAt,
        int livesRemaining) {
}
