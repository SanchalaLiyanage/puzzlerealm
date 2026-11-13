package com.puzzlerealm.backend.fishgame.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

@ConfigurationProperties("app.fish-game.api")
public record FishGameApiProperties(String url, Duration connectTimeout, Duration readTimeout,
        int maxRetryAttempts, Duration retryBackoff, int circuitBreakerFailureThreshold,
        Duration circuitBreakerResetDuration) {
    @ConstructorBinding
    public FishGameApiProperties {
        if (url == null || url.isBlank())
            url = "https://marcconrad.com/uob/fish/api.php";
        if (connectTimeout == null)
            connectTimeout = Duration.ofSeconds(3);
        if (readTimeout == null)
            readTimeout = Duration.ofSeconds(5);
        if (maxRetryAttempts < 0)
            maxRetryAttempts = 2;
        if (retryBackoff == null || retryBackoff.isNegative() || retryBackoff.isZero())
            retryBackoff = Duration.ofMillis(200);
        if (circuitBreakerFailureThreshold < 1)
            circuitBreakerFailureThreshold = 5;
        if (circuitBreakerResetDuration == null || circuitBreakerResetDuration.isNegative()
                || circuitBreakerResetDuration.isZero())
            circuitBreakerResetDuration = Duration.ofSeconds(30);
    }

    public FishGameApiProperties(String url, Duration connectTimeout, Duration readTimeout) {
        this(url, connectTimeout, readTimeout, 2, Duration.ofMillis(200), 5, Duration.ofSeconds(30));
    }
}
