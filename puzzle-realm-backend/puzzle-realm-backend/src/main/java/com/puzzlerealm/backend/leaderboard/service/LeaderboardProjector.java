package com.puzzlerealm.backend.leaderboard.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher.DispatchedDomainEvent;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.leaderboard.domain.LeaderboardGame;
import com.puzzlerealm.backend.leaderboard.entity.ScoreAward;
import com.puzzlerealm.backend.leaderboard.repository.ScoreAwardRepository;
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
 * Event consumer that turns solved-game events into {@link ScoreAward} rows. It reacts only to outbox deliveries.
 * Delivery is at-least-once, so each application is guarded by the processed-events ledger plus the unique
 * {@code event_id} on the award; the ledger entry and the award commit atomically, so a retry never adds points twice.
 * Fish Rescue recovery (RECOVERY_GRANTED) only extends a deadline and awards no points, so it is deliberately ignored:
 * whatever the player later scores in the resumed round arrives as an ordinary ROUND_SOLVED event.
 */
@Component
public class LeaderboardProjector {
    static final String CONSUMER = "leaderboard";
    private static final Logger log = LoggerFactory.getLogger(LeaderboardProjector.class);

    private final ProcessedDomainEventRepository processed;
    private final ScoreAwardRepository awards;
    private final GameSessionRepository sessions;
    private final ObjectMapper json;
    private final Clock clock;

    public LeaderboardProjector(ProcessedDomainEventRepository processed, ScoreAwardRepository awards,
            GameSessionRepository sessions, ObjectMapper json, Clock clock) {
        this.processed = processed;
        this.awards = awards;
        this.sessions = sessions;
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
                || awards.existsByEventId(event.eventId())) {
            log.info("leaderboard_event_skipped reason=already_processed eventId={}", event.eventId());
            return;
        }
        JsonNode payload = parse(event);
        UUID playerId = UUID.fromString(payload.required("playerId").asText());
        int points = payload.path(round ? "earnedScore" : "points").asInt(0);
        LeaderboardGame game = round
                ? sessions.findById(UUID.fromString(payload.required("sessionId").asText()))
                        .map(s -> LeaderboardGame.fromGameType(s.getGameType())).orElse(null)
                : LeaderboardGame.OCEAN_QUEST;
        if (game == null || points <= 0) {
            log.info("leaderboard_event_skipped reason=no_points eventId={}", event.eventId());
        } else {
            awards.save(new ScoreAward(event.eventId(), playerId, game, points, occurredAt(payload)));
        }
        processed.save(new ProcessedDomainEvent(CONSUMER, event.eventId(), clock.instant()));
    }

    /** The score-award timestamp is the moment the game recorded the score, not when this consumer ran. */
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
