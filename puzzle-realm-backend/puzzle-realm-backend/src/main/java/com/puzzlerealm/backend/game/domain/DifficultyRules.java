package com.puzzlerealm.backend.game.domain;

import java.time.Duration;

public record DifficultyRules(Duration roundDuration, int maxAttempts, int initialLives, int maxRounds,
        int baseScore) {
}
