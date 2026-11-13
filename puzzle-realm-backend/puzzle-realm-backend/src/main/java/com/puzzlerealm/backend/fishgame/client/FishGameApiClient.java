package com.puzzlerealm.backend.fishgame.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.puzzlerealm.backend.fishgame.config.FishGameApiProperties;
import com.puzzlerealm.backend.fishgame.domain.FishGamePuzzle;
import com.puzzlerealm.backend.fishgame.dto.FishGameApiResponse;
import com.puzzlerealm.backend.fishgame.exception.FishGameProviderException;
import com.puzzlerealm.backend.fishgame.exception.FishGameProviderException.Category;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class FishGameApiClient {
    private static final Logger log = LoggerFactory.getLogger(FishGameApiClient.class);
    private final RestClient client;
    private final ObjectMapper mapper = new ObjectMapper();
    private final FishGameApiProperties properties;
    private final MeterRegistry metrics;
    private final AtomicBoolean halfOpenProbe = new AtomicBoolean();
    private int failures;
    private Instant openedAt;

    @Autowired
    public FishGameApiClient(FishGameApiProperties properties, MeterRegistry metrics) {
        this.properties = properties;
        this.metrics = metrics;
        var http = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(properties.readTimeout());
        client = RestClient.builder().requestFactory(factory).baseUrl(properties.url()).build();
        metrics.gauge("fish_game_provider_circuit_open", this, ignored -> isOpen() ? 1 : 0);
    }

    public FishGameApiClient(FishGameApiProperties properties) {
        this(properties, new SimpleMeterRegistry());
    }

    public FishGamePuzzle retrievePuzzle() {
        if (!allowRequest())
            throw new FishGameProviderException(Category.CIRCUIT_OPEN, "Fish Game circuit breaker is open");
        Instant started = Instant.now();
        try {
            FishGamePuzzle puzzle = withRetries();
            success();
            return puzzle;
        } catch (FishGameProviderException ex) {
            if (ex.category() != Category.INVALID_RESPONSE)
                failure();
            metrics.counter("fish_game_provider_errors", "category", ex.category().name()).increment();
            throw ex;
        } finally {
            metrics.timer("fish_game_provider_latency").record(Duration.between(started, Instant.now()));
        }
    }

    private FishGamePuzzle withRetries() {
        FishGameProviderException last = null;
        for (int attempt = 0; attempt <= properties.maxRetryAttempts(); attempt++)
            try {
                metrics.counter("fish_game_provider_requests").increment();
                return retrieveOnce();
            } catch (FishGameProviderException ex) {
                last = ex;
                if (!retryable(ex) || attempt == properties.maxRetryAttempts())
                    break;
                metrics.counter("fish_game_provider_retries").increment();
                log.warn("fish_provider operation=retrieve attempt={} outcome=retry category={}", attempt + 1,
                        ex.category());
                backoff(attempt);
            }
        log.warn("fish_provider requestId={} operation=retrieve outcome=failed category={}",
                MDC.get("requestId"), last.category());
        throw last;
    }

    private FishGamePuzzle retrieveOnce() {
        try {
            String payload = client.get().retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        int status = response.getStatusCode().value();
                        throw new FishGameProviderException(
                                status >= 500 ? Category.UNAVAILABLE : Category.INVALID_RESPONSE,
                                "Fish Game provider returned HTTP " + status);
                    }).body(String.class);
            return validate(mapper.readValue(payload, FishGameApiResponse.class));
        } catch (FishGameProviderException ex) {
            throw ex;
        } catch (JsonProcessingException ex) {
            throw new FishGameProviderException(Category.INVALID_RESPONSE,
                    "Fish Game response is not valid JSON", ex);
        } catch (RestClientException ex) {
            throw transport(ex);
        }
    }

    private FishGameProviderException transport(RestClientException ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause())
            if (cause instanceof SocketTimeoutException)
                return new FishGameProviderException(Category.TIMEOUT, "Fish Game request timed out", ex);
        return new FishGameProviderException(Category.UNAVAILABLE, "Fish Game provider is unavailable", ex);
    }

    private FishGamePuzzle validate(FishGameApiResponse response) {
        if (response == null || response.question() == null || response.question().isBlank())
            throw invalid("missing question URL");
        try {
            URI image = URI.create(response.question());
            if (!"https".equalsIgnoreCase(image.getScheme()) || image.getHost() == null)
                throw invalid("question URL must use HTTPS");
            if (response.fish() == null || response.fish() < 0)
                throw invalid("invalid fish count");
            if (response.chest() == null || response.chest() < 0)
                throw invalid("invalid chest count");
            return new FishGamePuzzle(image, response.fish(), response.chest());
        } catch (IllegalArgumentException ex) {
            throw new FishGameProviderException(Category.INVALID_RESPONSE,
                    "Fish Game response has invalid question URL", ex);
        }
    }

    private FishGameProviderException invalid(String message) {
        return new FishGameProviderException(Category.INVALID_RESPONSE, "Fish Game response has " + message);
    }

    private boolean retryable(FishGameProviderException ex) {
        return ex.category() == Category.UNAVAILABLE || ex.category() == Category.TIMEOUT;
    }

    private void backoff(int attempt) {
        try {
            Thread.sleep(properties.retryBackoff().multipliedBy(1L << Math.min(attempt, 4)).toMillis());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new FishGameProviderException(Category.UNAVAILABLE, "Fish Game retry interrupted", ex);
        }
    }

    private synchronized boolean allowRequest() {
        if (openedAt == null)
            return true;
        if (Instant.now().isBefore(openedAt.plus(properties.circuitBreakerResetDuration())))
            return false;
        return halfOpenProbe.compareAndSet(false, true);
    }

    private synchronized void success() {
        failures = 0;
        openedAt = null;
        halfOpenProbe.set(false);
    }

    private synchronized void failure() {
        if (openedAt != null || ++failures >= properties.circuitBreakerFailureThreshold())
            openedAt = Instant.now();
        halfOpenProbe.set(false);
    }

    private synchronized boolean isOpen() {
        return openedAt != null
                && Instant.now().isBefore(openedAt.plus(properties.circuitBreakerResetDuration()));
    }
}
