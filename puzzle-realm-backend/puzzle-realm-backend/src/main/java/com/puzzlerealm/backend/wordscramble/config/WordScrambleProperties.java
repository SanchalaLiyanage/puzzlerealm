package com.puzzlerealm.backend.wordscramble.config;

import com.puzzlerealm.backend.game.domain.Difficulty;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Per-difficulty Word Scramble rules. Every value is a proposed default that can be overridden in
 * {@code application.yml} under {@code app.word-scramble.{easy|medium|hard}}.
 */
@ConfigurationProperties("app.word-scramble")
public record WordScrambleProperties(Tier easy, Tier medium, Tier hard) {

    public record Tier(Integer minLength, Integer maxLength, Integer maxAttempts, Duration duration) {
        Tier withDefaults(int defaultMin, int defaultMax, int defaultAttempts, Duration defaultDuration) {
            Tier resolved = new Tier(
                    minLength == null ? defaultMin : minLength,
                    maxLength == null ? defaultMax : maxLength,
                    maxAttempts == null ? defaultAttempts : maxAttempts,
                    duration == null ? defaultDuration : duration);
            if (resolved.minLength < 3 || resolved.maxLength < resolved.minLength)
                throw new IllegalArgumentException("Invalid Word Scramble length range");
            if (resolved.maxAttempts < 1)
                throw new IllegalArgumentException("Word Scramble needs at least one attempt");
            if (resolved.duration.isZero() || resolved.duration.isNegative())
                throw new IllegalArgumentException("Word Scramble duration must be positive");
            return resolved;
        }
    }

    public WordScrambleProperties {
        easy = (easy == null ? new Tier(null, null, null, null) : easy).withDefaults(3, 4, 5,
                Duration.ofSeconds(120));
        medium = (medium == null ? new Tier(null, null, null, null) : medium).withDefaults(5, 6, 4,
                Duration.ofSeconds(90));
        hard = (hard == null ? new Tier(null, null, null, null) : hard).withDefaults(7, 9, 3,
                Duration.ofSeconds(60));
    }

    public Tier forDifficulty(Difficulty difficulty) {
        return switch (difficulty) {
        case EASY -> easy;
        case MEDIUM -> medium;
        case HARD -> hard;
        };
    }
}
