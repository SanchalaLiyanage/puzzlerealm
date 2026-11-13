package com.puzzlerealm.backend.event.model;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public record RecoveryGrantedEvent(UUID eventId, UUID sessionId, UUID sourceRoundId, UUID playerId,
        UUID challengeId, Duration rewardDuration, Instant newDeadlineAt, Instant occurredAt) {
}
