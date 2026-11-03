package com.puzzlerealm.backend.event.model;
import java.util.UUID;
public record GameStartedEvent(UUID sessionId, UUID playerId) { }
