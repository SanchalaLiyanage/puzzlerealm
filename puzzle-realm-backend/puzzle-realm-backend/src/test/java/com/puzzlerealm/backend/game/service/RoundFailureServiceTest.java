package com.puzzlerealm.backend.game.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.event.model.RecoveryOfferedEvent;
import com.puzzlerealm.backend.fishrescue.service.FishRescueEligibilityService;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameRoundRepository;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class RoundFailureServiceTest {
    private static final Instant NOW = Instant.parse("2026-11-02T10:00:00Z");

    @Test
    void codebreakDeadlineOffersOneRecoveryAndDeductsOneLifeOnly() {
        Fixture fixture = fixture(GameType.CODEBREAK, Duration.ZERO, 1);
        fixture.service.expire(fixture.session.getId(), fixture.playerId);
        fixture.service.expire(fixture.session.getId(), fixture.playerId);
        assertEquals(GameRoundStatus.EXPIRED, fixture.round.getStatus());
        assertEquals(GameSessionStatus.RECOVERY_PENDING, fixture.session.getStatus());
        assertEquals(2, fixture.session.getRemainingLives());
        assertEquals(0, fixture.session.getRecoveryCount());
        assertEquals(fixture.round.getId(), fixture.session.getRecoverySourceRoundId());
        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(fixture.events, times(3)).publishEvent(event.capture());
        RecoveryOfferedEvent offered = event.getAllValues().stream()
                .filter(RecoveryOfferedEvent.class::isInstance).map(RecoveryOfferedEvent.class::cast)
                .findFirst().orElseThrow();
        assertEquals(fixture.playerId, offered.playerId());
        assertEquals(fixture.session.getId(), offered.sessionId());
        assertEquals(fixture.round.getId(), offered.roundId());
    }

    @Test
    void wordScrambleDeadlineAlsoOffersRecovery() {
        Fixture fixture = fixture(GameType.WORD_SCRAMBLE, Duration.ZERO, 1);
        fixture.service.expire(fixture.session.getId(), fixture.playerId);
        assertEquals(GameRoundStatus.EXPIRED, fixture.round.getStatus());
        assertEquals(GameSessionStatus.RECOVERY_PENDING, fixture.session.getStatus());
        assertEquals(0, fixture.session.getRecoveryCount());
    }

    @Test
    void roundBeforeDeadlineIsLeftActiveWithoutLifeLossOrEvents() {
        Fixture fixture = fixture(GameType.CODEBREAK, Duration.ofMinutes(1), 1);
        fixture.service.expire(fixture.session.getId(), fixture.playerId);
        assertEquals(GameRoundStatus.ACTIVE, fixture.round.getStatus());
        assertEquals(GameSessionStatus.ACTIVE, fixture.session.getStatus());
        assertEquals(3, fixture.session.getRemainingLives());
        verifyNoInteractions(fixture.events);
    }

    @Test
    void solvedRoundCannotBecomeRecoveryEligible() {
        Fixture fixture = fixture(GameType.CODEBREAK, Duration.ofMinutes(1), 1);
        fixture.round.solve(NOW);
        fixture.service.expire(fixture.session.getId(), fixture.playerId);
        assertEquals(GameRoundStatus.SOLVED, fixture.round.getStatus());
        assertEquals(GameSessionStatus.ACTIVE, fixture.session.getStatus());
        verifyNoInteractions(fixture.events);
    }

    @Test
    void configuredZeroRecoveryLimitNeverOffersRecovery() {
        Fixture fixture = fixture(GameType.CODEBREAK, Duration.ZERO, 0);
        fixture.service.expire(fixture.session.getId(), fixture.playerId);
        // No recovery is possible, so the round and session must end rather than being left in an unplayable ACTIVE state.
        assertEquals(GameRoundStatus.FAILED, fixture.round.getStatus());
        assertEquals(GameSessionStatus.FAILED, fixture.session.getStatus());
        assertEquals(2, fixture.session.getRemainingLives());
        ArgumentCaptor<Object> published = ArgumentCaptor.forClass(Object.class);
        verify(fixture.events, times(3)).publishEvent(published.capture());
        assertEquals(1, published.getAllValues().stream()
                .filter(com.puzzlerealm.backend.event.model.RoundFailedEvent.class::isInstance).count());
    }

    private Fixture fixture(GameType type, Duration roundDuration, int maxRecoveries) {
        UUID playerId = UUID.randomUUID();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        GameSessionRepository sessions = mock(GameSessionRepository.class);
        GameRoundRepository rounds = mock(GameRoundRepository.class);
        ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
        GameSession session = new GameSession(playerId, type, Difficulty.EASY, NOW, NOW.plusSeconds(600));
        GameRound round = new GameRound(session.getId(), 1);
        round.activate(NOW, roundDuration);
        when(sessions.findByIdAndPlayerIdForUpdate(session.getId(), playerId))
                .thenReturn(Optional.of(session));
        when(rounds.findTopByGameSessionIdOrderByRoundNumberDesc(session.getId()))
                .thenReturn(Optional.of(round));
        return new Fixture(playerId, session, round, events, new RoundFailureService(sessions, rounds, clock,
                events, new FishRescueEligibilityService(maxRecoveries)));
    }

    private record Fixture(UUID playerId, GameSession session, GameRound round,
            ApplicationEventPublisher events, RoundFailureService service) {
    }
}
