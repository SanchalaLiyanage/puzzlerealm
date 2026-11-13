package com.puzzlerealm.backend.fishrescue.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.fishgame.client.FishGameApiClient;
import com.puzzlerealm.backend.fishgame.domain.FishGamePuzzle;
import com.puzzlerealm.backend.fishgame.exception.FishGameProviderException;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.Start;
import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.Answer;
import com.puzzlerealm.backend.fishrescue.entity.FishRescueAttempt;
import com.puzzlerealm.backend.fishrescue.entity.FishRescueChallenge;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueAttemptRepository;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeRepository;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.fishrescue.config.RecoveryRewardProperties;
import org.springframework.context.ApplicationEventPublisher;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class FishRescueChallengeServiceTest {
    private final FishRescueChallengeRepository challenges = mock(FishRescueChallengeRepository.class);
    private final FishRescueAttemptRepository attempts = mock(FishRescueAttemptRepository.class);
    private final PlayerProfileRepository profiles = mock(PlayerProfileRepository.class);
    private final CurrentUserProvider current = mock(CurrentUserProvider.class);
    private final FishGameApiClient api = mock(FishGameApiClient.class);
    private final FishRescueReservationService reservations = mock(FishRescueReservationService.class);
    private final FishRescueChallengeFinalizationService finalization = mock(
            FishRescueChallengeFinalizationService.class);
    private final GameSessionRepository sessions = mock(GameSessionRepository.class);
    private final RecoveryRewardProperties rewards = new RecoveryRewardProperties(null, null, null, null,
            null);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final DomainEventOutboxService outbox = mock(DomainEventOutboxService.class);
    private final FishRescueChallengeService service = new FishRescueChallengeService(challenges, attempts,
            profiles, current,
            api, reservations, finalization, sessions, rewards, events, outbox,
            Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

    @Test
    void reservesThenFetchesThenFinalizesWithoutExposingAnswers() {
        UUID sessionId = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        UUID roundId = UUID.randomUUID();
        UUID token = UUID.randomUUID();
        UUID challengeId = UUID.randomUUID();
        when(reservations.reserve(sessionId)).thenReturn(new FishRescueReservationService.ReservationDecision(
                playerId, sessionId, roundId, token, null));
        when(api.retrievePuzzle()).thenAnswer(invocation -> {
            assertEquals(false, TransactionSynchronizationManager.isActualTransactionActive());
            return new FishGamePuzzle(URI.create("https://example.test/fish.png"), 2, 7);
        });
        FishRescueChallenge challenge = mock(FishRescueChallenge.class);
        when(finalization.finalizeChallenge(eq(playerId), eq(sessionId), eq(roundId), eq(token), any()))
                .thenReturn(challenge);
        when(challenge.getId()).thenReturn(challengeId);
        when(challenge.getImageUrl()).thenReturn("https://example.test/fish.png");
        when(challenge.getStatus()).thenReturn(FishRescueChallengeStatus.ACTIVE);
        when(challenge.getExpiresAt()).thenReturn(Instant.EPOCH.plusSeconds(60));

        var result = service.start(new Start(sessionId));

        assertEquals(challengeId, result.challengeId());
        assertEquals("https://example.test/fish.png", result.imageUrl());
        verify(api).retrievePuzzle();
        verify(finalization).finalizeChallenge(eq(playerId), eq(sessionId), eq(roundId), eq(token), any());
    }

    @Test
    void providerFailureMarksOnlyTheMatchingReservationRetryable() {
        UUID sessionId = UUID.randomUUID();
        UUID roundId = UUID.randomUUID();
        UUID token = UUID.randomUUID();
        when(reservations.reserve(sessionId)).thenReturn(new FishRescueReservationService.ReservationDecision(
                UUID.randomUUID(), sessionId, roundId, token, null));
        when(api.retrievePuzzle()).thenThrow(new FishGameProviderException("timeout"));

        assertThrows(FishGameProviderException.class, () -> service.start(new Start(sessionId)));

        verify(reservations).providerFailed(roundId, token, "PROVIDER_UNAVAILABLE");
        verify(finalization, never()).finalizeChallenge(any(), any(), any(), any(), any());
    }

    @Test
    void duplicateStartReturnsExistingChallengeWithoutCallingProvider() {
        UUID sessionId = UUID.randomUUID();
        FishRescueChallenge challenge = mock(FishRescueChallenge.class);
        when(reservations.reserve(sessionId)).thenReturn(
                new FishRescueReservationService.ReservationDecision(null, null, null, null, challenge));
        when(challenge.getId()).thenReturn(UUID.randomUUID());
        when(challenge.getImageUrl()).thenReturn("https://example.test/fish.png");
        when(challenge.getStatus()).thenReturn(FishRescueChallengeStatus.ACTIVE);
        when(challenge.getExpiresAt()).thenReturn(Instant.EPOCH.plusSeconds(60));

        service.start(new Start(sessionId));

        verify(api, never()).retrievePuzzle();
    }

    @Test
    void correctAnswerPersistsAttemptAndCompletesChallenge() {
        UUID userId = UUID.randomUUID();
        UUID challengeId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        PlayerProfile player = new PlayerProfile(
                new User("player@example.test", "player", "hash", Instant.EPOCH), Instant.EPOCH);
        FishRescueChallenge challenge = activeChallenge(player, 4);
        when(current.userId()).thenReturn(userId);
        when(profiles.findByUserId(userId)).thenReturn(Optional.of(player));
        when(challenges.findByIdAndPlayerIdForUpdate(challengeId, player.getId()))
                .thenReturn(Optional.of(challenge));
        when(attempts.findByChallengeIdAndRequestId(challengeId, requestId)).thenReturn(Optional.empty());
        when(sessions.findByIdAndPlayerIdForUpdate(challenge.getGameSession().getId(), player.getId()))
                .thenReturn(Optional.of(challenge.getGameSession()));

        var result = service.answer(challengeId, new Answer(requestId, 4));

        assertEquals(true, result.correct());
        assertEquals(FishRescueChallengeStatus.COMPLETED, result.status());
        verify(attempts).save(any(FishRescueAttempt.class));
        assertEquals(Instant.EPOCH, challenge.getRewardAppliedAt());
    }

    @Test
    void duplicateRequestWithDifferentAnswerIsAConflict() {
        UUID userId = UUID.randomUUID();
        UUID challengeId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        PlayerProfile player = new PlayerProfile(
                new User("player@example.test", "player", "hash", Instant.EPOCH), Instant.EPOCH);
        FishRescueChallenge challenge = activeChallenge(player, 4);
        FishRescueAttempt prior = new FishRescueAttempt(challenge, requestId, 4, true,
                FishRescueChallengeStatus.COMPLETED, true, Instant.EPOCH.plusSeconds(60), Instant.EPOCH);
        when(current.userId()).thenReturn(userId);
        when(profiles.findByUserId(userId)).thenReturn(Optional.of(player));
        when(challenges.findByIdAndPlayerIdForUpdate(challengeId, player.getId()))
                .thenReturn(Optional.of(challenge));
        when(attempts.findByChallengeIdAndRequestId(challengeId, requestId)).thenReturn(Optional.of(prior));

        assertThrows(InvalidGameStateException.class,
                () -> service.answer(challengeId, new Answer(requestId, 5)));
        verify(attempts, never()).save(any());
    }

    @Test
    void terminalChallengeRejectsNewRequestAndNegativeCountIsInvalid() {
        UUID userId = UUID.randomUUID();
        UUID challengeId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        PlayerProfile player = new PlayerProfile(
                new User("player@example.test", "player", "hash", Instant.EPOCH), Instant.EPOCH);
        FishRescueChallenge challenge = activeChallenge(player, 4);
        challenge.complete(Instant.EPOCH.plusSeconds(1));
        when(current.userId()).thenReturn(userId);
        when(profiles.findByUserId(userId)).thenReturn(Optional.of(player));
        when(challenges.findByIdAndPlayerIdForUpdate(challengeId, player.getId()))
                .thenReturn(Optional.of(challenge));
        when(attempts.findByChallengeIdAndRequestId(challengeId, requestId)).thenReturn(Optional.empty());

        assertThrows(InvalidGameStateException.class,
                () -> service.answer(challengeId, new Answer(requestId, 4)));
        assertThrows(IllegalArgumentException.class,
                () -> service.answer(challengeId, new Answer(requestId, -1)));
        verify(attempts, never()).save(any());
    }

    private FishRescueChallenge activeChallenge(PlayerProfile player, int expectedFish) {
        GameSession session = new GameSession(player.getId(), GameType.CODEBREAK, Difficulty.EASY,
                Instant.EPOCH, Instant.EPOCH.plusSeconds(600));
        GameRound round = new GameRound(session.getId(), 1);
        round.activate(Instant.EPOCH, java.time.Duration.ZERO);
        round.expire(Instant.EPOCH);
        round.grantRecoveryEligibility();
        session.offerRecovery(round.getId());
        return new FishRescueChallenge(player, session, round, "https://example.test/fish.png", expectedFish,
                7,
                Instant.EPOCH, Instant.EPOCH.plusSeconds(60));
    }
}
