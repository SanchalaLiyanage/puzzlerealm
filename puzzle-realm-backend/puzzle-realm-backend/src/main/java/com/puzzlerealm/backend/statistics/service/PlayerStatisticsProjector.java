package com.puzzlerealm.backend.statistics.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher.DispatchedDomainEvent;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.statistics.entity.PlayerGameStatistics;
import com.puzzlerealm.backend.statistics.entity.ProcessedDomainEvent;
import com.puzzlerealm.backend.statistics.repository.PlayerGameStatisticsRepository;
import com.puzzlerealm.backend.statistics.repository.ProcessedDomainEventRepository;
import java.time.Clock;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Event consumer that maintains {@link PlayerGameStatistics}. It knows nothing about game internals: it
 * reacts only to outbox deliveries. Delivery is at-least-once, so every application is guarded by the
 * {@code processed_domain_events} ledger; the ledger insert and the statistics update commit atomically,
 * which makes a redelivered event a no-op instead of a double count.
 */
@Component
public class PlayerStatisticsProjector {
    static final String CONSUMER = "player-statistics";
    private static final Logger log = LoggerFactory.getLogger(PlayerStatisticsProjector.class);

    private final ProcessedDomainEventRepository processed;
    private final PlayerGameStatisticsRepository statistics;
    private final GameSessionRepository sessions;
    private final ObjectMapper json;
    private final Clock clock;

    public PlayerStatisticsProjector(ProcessedDomainEventRepository processed,
            PlayerGameStatisticsRepository statistics, GameSessionRepository sessions, ObjectMapper json,
            Clock clock) {
        this.processed = processed;
        this.statistics = statistics;
        this.sessions = sessions;
        this.json = json;
        this.clock = clock;
    }

    @EventListener
    @Transactional
    public void on(DispatchedDomainEvent event) {
        boolean won = EventTypes.ROUND_SOLVED.equals(event.eventType());
        boolean lost = EventTypes.ROUND_FAILED.equals(event.eventType());
        if (!won && !lost)
            return;
        if (processed.existsByConsumerAndEventId(CONSUMER, event.eventId())) {
            log.info("statistics_event_skipped reason=already_processed eventId={}", event.eventId());
            return;
        }
        JsonNode payload = parse(event);
        UUID sessionId = UUID.fromString(payload.required("sessionId").asText());
        UUID playerId = UUID.fromString(payload.required("playerId").asText());
        GameType gameType = sessions.findById(sessionId).map(s -> s.getGameType()).orElse(null);
        if (gameType == null) {
            log.warn("statistics_event_skipped reason=unknown_session eventId={}", event.eventId());
        } else {
            var now = clock.instant();
            PlayerGameStatistics row = statistics.findByPlayerIdAndGameType(playerId, gameType)
                    .orElseGet(() -> new PlayerGameStatistics(playerId, gameType, now));
            if (won)
                row.recordWin(payload.path("earnedScore").asInt(0), now);
            else
                row.recordLoss(now);
            statistics.save(row);
        }
        processed.save(new ProcessedDomainEvent(CONSUMER, event.eventId(), clock.instant()));
    }

    private JsonNode parse(DispatchedDomainEvent event) {
        try {
            return json.readTree(event.payload());
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Malformed " + event.eventType() + " payload for event " + event.eventId(), ex);
        }
    }
}
