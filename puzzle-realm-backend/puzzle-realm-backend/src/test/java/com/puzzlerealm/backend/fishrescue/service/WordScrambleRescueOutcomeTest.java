package com.puzzlerealm.backend.fishrescue.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.event.model.RoundFailedEvent;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.fishgame.client.FishGameApiClient;
import com.puzzlerealm.backend.fishrescue.config.RecoveryRewardProperties;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.Answer;
import com.puzzlerealm.backend.fishrescue.entity.FishRescueChallenge;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueAttemptRepository;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeRepository;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** Fish Rescue outcomes for a Word Scramble round: the recovery decision is always taken by the server. */
class WordScrambleRescueOutcomeTest {
    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    private final FishRescueChallengeRepository challenges = mock(FishRescueChallengeRepository.class);
    private final FishRescueAttemptRepository attempts = mock(FishRescueAttemptRepository.class);
    private final PlayerProfileRepository profiles = mock(PlayerProfileRepository.class);
    private final CurrentUserProvider current = mock(CurrentUserProvider.class);
    private final GameSessionRepository sessions = mock(GameSessionRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final DomainEventOutboxService outbox = mock(DomainEventOutboxService.class);
    private final UUID userId = UUID.randomUUID();
    private final UUID challengeId = UUID.randomUUID();

    private PlayerProfile player;
    private GameSession session;
    private GameRound round;
    private FishRescueChallenge challenge;

    private FishRescueChallengeService service(Instant now) {
        return new FishRescueChallengeService(challenges, attempts, profiles, current,
                mock(FishGameApiClient.class), mock(FishRescueReservationService.class),
                mock(FishRescueChallengeFinalizationService.class), sessions,
                new RecoveryRewardProperties(null, null, null, null, null), events, outbox,
                Clock.fixed(now, ZoneOffset.UTC));
    }

    @BeforeEach
    void setUp() {
        player = new PlayerProfile(new User("p@example.test", "player", "hash", T0), T0);
        session = new GameSession(player.getId(), GameType.WORD_SCRAMBLE, Difficulty.MEDIUM, T0,
                T0.plusSeconds(90));
        round = new GameRound(session.getId(), 1);
        round.activate(T0, Duration.ofSeconds(90));
        round.expire(T0.plusSeconds(90));
        round.markAttemptsExhausted();
        round.grantRecoveryEligibility();
        session.offerRecovery(round.getId());
        challenge = new FishRescueChallenge(player, session, round, "https://example.test/fish.png", 4, 7,
                T0.plusSeconds(90), T0.plusSeconds(150));
        when(current.userId()).thenReturn(userId);
        when(profiles.findByUserId(userId)).thenReturn(Optional.of(player));
        when(challenges.findByIdAndPlayerIdForUpdate(challengeId, player.getId()))
                .thenReturn(Optional.of(challenge));
        when(attempts.findByChallengeIdAndRequestId(any(), any())).thenReturn(Optional.empty());
        when(sessions.findByIdAndPlayerIdForUpdate(session.getId(), player.getId()))
                .thenReturn(Optional.of(session));
    }

    @Test
    void correctFishCountResumesTheSameRoundWithTimeAndBonusAttemptsAndRecordsOneOutboxEvent() {
        var result = service(T0.plusSeconds(100)).answer(challengeId, new Answer(UUID.randomUUID(), 4));

        assertTrue(result.recoveryGranted());
        assertEquals(GameRoundStatus.ACTIVE, round.getStatus());
        assertEquals(GameSessionStatus.ACTIVE, session.getStatus());
        assertEquals(T0.plusSeconds(100).plusSeconds(45), round.getDeadlineAt()); // MEDIUM reward = 45 s
        assertEquals(2, round.getBonusAttempts());
        assertFalse(round.isAttemptsExhausted());
        assertEquals(1, session.getRecoveryCount());
        verify(outbox).record(org.mockito.ArgumentMatchers.eq(EventTypes.RECOVERY_GRANTED),
                org.mockito.ArgumentMatchers.eq("GameSession"),
                org.mockito.ArgumentMatchers.eq(session.getId()), any());
    }

    @Test
    void timeOnlyRecoveryDoesNotRestoreAttemptsWhenTheTimerCausedTheFailure() {
        GameSession timerSession = new GameSession(player.getId(), GameType.WORD_SCRAMBLE, Difficulty.EASY,
                T0, T0.plusSeconds(120));
        GameRound timerRound = new GameRound(timerSession.getId(), 1);
        timerRound.activate(T0, Duration.ofSeconds(90));
        timerRound.expire(T0.plusSeconds(90));
        timerRound.grantRecoveryEligibility();
        timerSession.offerRecovery(timerRound.getId());
        var timerChallenge = new FishRescueChallenge(player, timerSession, timerRound,
                "https://example.test/fish.png", 3, 7, T0.plusSeconds(90), T0.plusSeconds(150));
        when(challenges.findByIdAndPlayerIdForUpdate(challengeId, player.getId()))
                .thenReturn(Optional.of(timerChallenge));
        when(sessions.findByIdAndPlayerIdForUpdate(timerSession.getId(), player.getId()))
                .thenReturn(Optional.of(timerSession));

        assertTrue(service(T0.plusSeconds(95)).answer(challengeId, new Answer(UUID.randomUUID(), 3))
                .recoveryGranted());
        assertEquals(0, timerRound.getBonusAttempts());
    }

    @Test
    void wrongFishCountEndsTheRoundAndSessionAndPublishesRoundFailedOnce() {
        var result = service(T0.plusSeconds(100)).answer(challengeId, new Answer(UUID.randomUUID(), 9));

        assertFalse(result.correct());
        assertFalse(result.recoveryGranted());
        assertEquals(FishRescueChallengeStatus.FAILED, challenge.getStatus());
        assertEquals(GameRoundStatus.FAILED, round.getStatus());
        assertEquals(GameSessionStatus.FAILED, session.getStatus());
        assertEquals(0, session.getRecoveryCount());
        ArgumentCaptor<Object> published = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(published.capture());
        RoundFailedEvent failed = (RoundFailedEvent) published.getValue();
        assertEquals(session.getId(), failed.sessionId());
        assertEquals(round.getId(), failed.roundId());
        assertEquals(player.getId(), failed.playerId());
        verify(outbox, never()).record(any(), any(), any(), any());
    }

    @Test
    void lateAnswerAfterTheChallengeWindowEndsTheGameWithoutGrantingRecovery() {
        assertThrows(InvalidGameStateException.class,
                () -> service(T0.plusSeconds(151)).answer(challengeId, new Answer(UUID.randomUUID(), 4)));

        assertEquals(FishRescueChallengeStatus.EXPIRED, challenge.getStatus());
        assertEquals(GameRoundStatus.FAILED, round.getStatus());
        assertEquals(GameSessionStatus.FAILED, session.getStatus());
        assertEquals(0, round.getBonusAttempts());
        verify(events).publishEvent(any(RoundFailedEvent.class));
    }

    @Test
    void answerAfterASuccessfulRecoveryCannotGrantASecondReward() {
        var rescue = service(T0.plusSeconds(100));
        rescue.answer(challengeId, new Answer(UUID.randomUUID(), 4));

        assertThrows(InvalidGameStateException.class,
                () -> rescue.answer(challengeId, new Answer(UUID.randomUUID(), 4)));
        assertEquals(1, session.getRecoveryCount());
        assertEquals(2, round.getBonusAttempts());
    }
}
