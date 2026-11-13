package com.puzzlerealm.backend.fishrescue.config;

import com.puzzlerealm.backend.game.domain.Difficulty;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.fish-rescue.reward")
public record RecoveryRewardProperties(Duration easy, Duration medium, Duration hard, Duration maximum,
        Integer bonusAttempts) {
    public RecoveryRewardProperties {
        if (bonusAttempts == null)
            bonusAttempts = 2;
        if (easy == null)
            easy = Duration.ofSeconds(60);
        if (medium == null)
            medium = Duration.ofSeconds(45);
        if (hard == null)
            hard = Duration.ofSeconds(30);
        if (maximum == null)
            maximum = Duration.ofMinutes(5);
    }

    public Duration forDifficulty(Difficulty difficulty) {
        return switch (difficulty) {
        case EASY -> easy;
        case MEDIUM -> medium;
        case HARD -> hard;
        };
    }
}
