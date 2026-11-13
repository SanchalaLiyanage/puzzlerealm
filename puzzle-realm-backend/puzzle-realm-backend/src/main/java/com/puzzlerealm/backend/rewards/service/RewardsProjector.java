package com.puzzlerealm.backend.rewards.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher.DispatchedDomainEvent;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.rewards.entity.RewardLedgerEntry;
import com.puzzlerealm.backend.rewards.repository.RewardLedgerRepository;
import com.puzzlerealm.backend.statistics.entity.ProcessedDomainEvent;
import com.puzzlerealm.backend.statistics.repository.ProcessedDomainEventRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Event consumer that credits reward points when a game is solved. It reacts only to outbox deliveries and never
 * calls into the game modules' write paths, so Rewards stays loosely coupled to the games. Delivery is at-least-once:
 * the processed-events ledger plus the unique {@code event_id} on the ledger entry make a redelivery a no-op, and the
 * ledger entry, the ledger-of-processed-events row and any achievement unlock commit atomically.
 */
@Component
public class RewardsProjector {
    static final String CONSUMER = "rewards";
    private static final Logger log = LoggerFactory.getLogger(RewardsProjector.class);

    private final ProcessedDomainEventRepository processed;
    private final RewardLedgerRepository ledger;
    private final GameSessionRepository sessions;
    private final RewardAchievementService achievements;
    private final ObjectMapper json;
    private final Clock clock;

    public RewardsProjector(ProcessedDomainEventRepository processed, RewardLedgerRepository ledger,
            GameSessionRepository sessions,
            RewardAchievementService achievements, ObjectMapper json, Clock clock) {
        this.processed = processed;
        this.ledger = ledger;
        this.sessions = sessions;
        this.achievements = achievements;
        this.json = json;
        this.clock = clock;
    }

    @EventListener
    @Transactional
    public void on(DispatchedDomainEvent event) {
        boolean round = EventTypes.ROUND_SOLVED.equals(event.eventType());
        boolean ocean = EventTypes.OCEAN_QUEST_CHALLENGE_SOLVED.equals(event.eventType());
        if (!round && !ocean)
            return;
        if (processed.existsByConsumerAndEventId(CONSUMER, event.eventId())
                || ledger.existsByEventId(event.eventId())) {
            log.info("rewards_event_skipped reason=already_processed eventId={}", event.eventId());
            return;
        }
        JsonNode payload = parse(event);
        UUID playerId = UUID.fromString(payload.required("playerId").asText());
        int points = payload.path(round ? "earnedScore" : "points").asInt(0);
        String source = round
                ? sessions.findById(UUID.fromString(payload.required("sessionId").asText()))
                        .map(s -> s.getGameType().name()).orElse(null)
                : RewardAchievementService.OCEAN_QUEST_SOURCE;
        if (source == null || points <= 0) {
            log.info("rewards_event_skipped reason=no_points eventId={}", event.eventId());
        } else {
            ledger.save(
                    RewardLedgerEntry.earned(event.eventId(), playerId, source, points, occurredAt(payload)));
            achievements.evaluate(playerId);
        }
        processed.save(new ProcessedDomainEvent(CONSUMER, event.eventId(), clock.instant()));
    }

    private Instant occurredAt(JsonNode payload) {
        JsonNode at = payload.get("occurredAt");
        return at == null || at.isNull() ? clock.instant() : json.convertValue(at, Instant.class);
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
