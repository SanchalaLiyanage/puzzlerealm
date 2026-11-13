package com.puzzlerealm.backend.event.model;

import java.time.Instant;
import java.util.UUID;

public record RecoveryOfferedEvent(UUID eventId, UUID sessionId, UUID roundId, UUID playerId,
        Instant occurredAt) {
}
