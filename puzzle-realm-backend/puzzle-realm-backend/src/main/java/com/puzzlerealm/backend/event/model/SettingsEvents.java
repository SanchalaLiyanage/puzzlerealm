package com.puzzlerealm.backend.event.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Payloads of the Settings domain events. Facts only: they name what changed, never the values and never any secret. */
public final class SettingsEvents {
    private SettingsEvents() {
    }

    public record Updated(UUID playerId, List<String> sections, Instant occurredAt) {
    }

    public record PasswordChanged(UUID userId, UUID playerId, Instant occurredAt) {
    }
}
