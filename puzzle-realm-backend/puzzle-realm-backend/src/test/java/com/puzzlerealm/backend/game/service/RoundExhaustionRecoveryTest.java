package com.puzzlerealm.backend.game.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.puzzlerealm.backend.event.model.RecoveryOfferedEvent;
import com.puzzlerealm.backend.event.model.RoundFailedEvent;
import com.puzzlerealm.backend.fishrescue.service.FishRescueEligibilityService;
import com.puzzlerealm.backend.game.domain.*;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.entity.RecoveryContinuationTransition;
import com.puzzlerealm.backend.game.repository.GameRoundRepository;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** Covers recovery after the attempt limit is reached, including the guess allowance restored by Fish Rescue. */
class RoundExhaustionRecoveryTest {
    private static final Instant NOW = Instant.parse("2026-11-02T10:00:00Z");
    private final UUID playerId = UUID.randomUUID();
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private GameSession session;
    private GameRound round;

    private RoundFailureService service(int maxRecoveries) {
        session = new GameSession(playerId, GameType.CODEBREAK, Difficulty.EASY, NOW, NOW.plusSeconds(600));
        round = new GameRound(session.getId(), 1);
        round.activate(NOW, Duration.ofMinutes(3));
        GameSessionRepository sessions = mock(GameSessionRepository.class);
        GameRoundRepository rounds = mock(GameRoundRepository.class);
        when(sessions.findByIdAndPlayerIdForUpdate(session.getId(), playerId))
                .thenReturn(Optional.of(session));
        when(rounds.findTopByGameSessionIdOrderByRoundNumberDesc(session.getId()))
                .thenReturn(Optional.of(round));
        return new RoundFailureService(sessions, rounds, Clock.fixed(NOW, ZoneOffset.UTC), events,
                new FishRescueEligibilityService(maxRecoveries));
    }

    @Test
    void exhaustedAttemptsOfferRecoveryWhenEligible() {
        service(1).exhaust(session.getId(), playerId);
        assertEquals(GameRoundStatus.EXPIRED, round.getStatus());
        assertEquals(GameSessionStatus.RECOVERY_PENDING, session.getStatus());
        assertTrue(round.isRecoveryAvailable());
        assertTrue(round.isAttemptsExhausted());
        assertEquals(2, session.getRemainingLives());
        verify(events).publishEvent(any(RecoveryOfferedEvent.class));
    }

    @Test
    void exhaustedAttemptsEndTheGameWhenRecoveryIsDisabled() {
        service(0).exhaust(session.getId(), playerId);
        assertEquals(GameRoundStatus.FAILED, round.getStatus());
        assertEquals(GameSessionStatus.FAILED, session.getStatus());
        assertFalse(round.isRecoveryAvailable());
        verify(events).publishEvent(any(RoundFailedEvent.class));
        verify(events, never()).publishEvent(any(RecoveryOfferedEvent.class));
    }

    @Test
    void exhaustingAnAlreadyClosedRoundIsANoOp() {
        RoundFailureService failures = service(1);
        round.solve(NOW);
        failures.exhaust(session.getId(), playerId);
        assertEquals(GameRoundStatus.SOLVED, round.getStatus());
        verifyNoInteractions(events);
    }

    @Test
    void successfulRecoveryAfterExhaustionRestoresTimeAndGuessesOnceOnly() {
        service(1).exhaust(session.getId(), playerId);
        Instant later = NOW.plusSeconds(5);
        RecoveryContinuationTransition.resume(session, round, later, Duration.ofSeconds(60),
                Duration.ofMinutes(5), 2);
        assertEquals(GameRoundStatus.ACTIVE, round.getStatus());
        assertEquals(GameSessionStatus.ACTIVE, session.getStatus());
        assertEquals(later.plusSeconds(60), round.getDeadlineAt());
        assertEquals(2, round.getBonusAttempts());
        assertEquals(1, session.getRecoveryCount());
        assertFalse(round.isAttemptsExhausted());
        // A second reward on the same round must be impossible (idempotency at the domain level).
        assertThrows(RuntimeException.class, () -> RecoveryContinuationTransition.resume(session, round,
                later, Duration.ofSeconds(60), Duration.ofMinutes(5), 2));
        assertEquals(2, round.getBonusAttempts());
    }

    @Test
    void timerRecoveryDoesNotGrantExtraGuesses() {
        RoundFailureService failures = service(1);
        round.expire(NOW.plusSeconds(181));
        session.loseLife();
        round.grantRecoveryEligibility();
        session.offerRecovery(round.getId());
        RecoveryContinuationTransition.resume(session, round, NOW.plusSeconds(190), Duration.ofSeconds(60),
                Duration.ofMinutes(5), 2);
        assertEquals(0, round.getBonusAttempts());
        assertNotNull(failures);
    }
}
