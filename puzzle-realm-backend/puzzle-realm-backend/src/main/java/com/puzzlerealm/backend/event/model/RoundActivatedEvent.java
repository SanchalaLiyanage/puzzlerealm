package com.puzzlerealm.backend.event.model;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import java.time.Instant;
import java.util.UUID;

/** A round moved PREPARING -> ACTIVE and its server-side deadline was persisted. */
public record RoundActivatedEvent(UUID eventId, UUID sessionId, UUID roundId, UUID playerId, GameType gameType, Difficulty difficulty, Instant deadlineAt, Instant occurredAt) { }
