package com.puzzlerealm.backend.statistics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.puzzlerealm.backend.event.model.RoundFailedEvent;
import com.puzzlerealm.backend.event.model.RoundSolvedEvent;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher.DispatchedDomainEvent;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.statistics.entity.PlayerGameStatistics;
import com.puzzlerealm.backend.statistics.entity.ProcessedDomainEvent;
import com.puzzlerealm.backend.statistics.repository.PlayerGameStatisticsRepository;
import com.puzzlerealm.backend.statistics.repository.ProcessedDomainEventRepository;
import com.puzzlerealm.backend.statistics.service.PlayerStatisticsProjector;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Delivery is at-least-once, so the consumer must be idempotent: a redelivered event must never double count. */
class PlayerStatisticsProjectorTest {
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
    private final ProcessedDomainEventRepository processed = mock(ProcessedDomainEventRepository.class);
    private final PlayerGameStatisticsRepository statistics = mock(PlayerGameStatisticsRepository.class);
    private final GameSessionRepository sessions = mock(GameSessionRepository.class);
    private final PlayerStatisticsProjector projector = new PlayerStatisticsProjector(processed, statistics,
            sessions, json, Clock.fixed(NOW, ZoneOffset.UTC));
    private final UUID playerId = UUID.randomUUID();
    private final GameSession session = new GameSession(playerId, GameType.WORD_SCRAMBLE, Difficulty.EASY,
            NOW, NOW.plusSeconds(120));
    private final Map<GameType, PlayerGameStatistics> rows = new HashMap<>();
    private final Set<UUID> ledger = new HashSet<>();

    PlayerStatisticsProjectorTest() {
        when(sessions.findById(session.getId())).thenReturn(Optional.of(session));
        when(statistics.findByPlayerIdAndGameType(any(), any()))
                .thenAnswer(i -> Optional.ofNullable(rows.get(i.<GameType>getArgument(1))));
        when(statistics.save(any())).thenAnswer(i -> {
            PlayerGameStatistics row = i.getArgument(0);
            rows.put(row.getGameType(), row);
            return row;
        });
        when(processed.existsByConsumerAndEventId(any(), any()))
                .thenAnswer(i -> ledger.contains(i.<UUID>getArgument(1)));
        when(processed.save(any())).thenAnswer(i -> {
            ProcessedDomainEvent row = i.getArgument(0);
            ledger.add(row.getEventId());
            return row;
        });
    }

    private DispatchedDomainEvent solved(UUID outboxId, int score) throws Exception {
        return new DispatchedDomainEvent(outboxId, EventTypes.ROUND_SOLVED,
                json.writeValueAsString(new RoundSolvedEvent(UUID.randomUUID(), session.getId(),
                        UUID.randomUUID(), playerId, score, NOW)));
    }

    private DispatchedDomainEvent failed(UUID outboxId) throws Exception {
        return new DispatchedDomainEvent(outboxId, EventTypes.ROUND_FAILED, json.writeValueAsString(
                new RoundFailedEvent(UUID.randomUUID(), session.getId(), UUID.randomUUID(), playerId, NOW)));
    }

    @Test
    void solvedEventCountsAWinAndItsScore() throws Exception {
        projector.on(solved(UUID.randomUUID(), 260));
        var row = rows.get(GameType.WORD_SCRAMBLE);
        assertEquals(1, row.getGamesPlayed());
        assertEquals(1, row.getGamesWon());
        assertEquals(0, row.getGamesLost());
        assertEquals(260, row.getTotalScore());
        assertEquals(260, row.getBestScore());
    }

    @Test
    void redeliveringTheSameEventIsANoOp() throws Exception {
        UUID outboxId = UUID.randomUUID();
        var delivery = solved(outboxId, 260);
        projector.on(delivery);
        projector.on(delivery);
        projector.on(delivery);

        var row = rows.get(GameType.WORD_SCRAMBLE);
        assertEquals(1, row.getGamesPlayed());
        assertEquals(260, row.getTotalScore());
        verify(processed, org.mockito.Mockito.times(1)).save(any(ProcessedDomainEvent.class));
    }

    @Test
    void distinctEventsAccumulateAndBestScoreIsTheMaximum() throws Exception {
        projector.on(solved(UUID.randomUUID(), 300));
        projector.on(solved(UUID.randomUUID(), 180));
        projector.on(failed(UUID.randomUUID()));
        var row = rows.get(GameType.WORD_SCRAMBLE);
        assertEquals(3, row.getGamesPlayed());
        assertEquals(2, row.getGamesWon());
        assertEquals(1, row.getGamesLost());
        assertEquals(480, row.getTotalScore());
        assertEquals(300, row.getBestScore());
    }

    @Test
    void unrelatedEventTypesAreIgnoredWithoutTouchingTheLedger() {
        projector.on(new DispatchedDomainEvent(UUID.randomUUID(), EventTypes.ROUND_EXPIRED, "{}"));
        projector.on(new DispatchedDomainEvent(UUID.randomUUID(), EventTypes.WORD_SCRAMBLE_ANSWER_SUBMITTED,
                "{}"));
        verify(processed, never()).save(any());
        verify(statistics, never()).save(any());
    }

    @Test
    void malformedPayloadFailsSoTheOutboxRetriesInsteadOfSilentlyDroppingTheEvent() {
        assertThrows(IllegalStateException.class, () -> projector
                .on(new DispatchedDomainEvent(UUID.randomUUID(), EventTypes.ROUND_SOLVED, "not json")));
        verify(processed, never()).save(any());
    }
}
