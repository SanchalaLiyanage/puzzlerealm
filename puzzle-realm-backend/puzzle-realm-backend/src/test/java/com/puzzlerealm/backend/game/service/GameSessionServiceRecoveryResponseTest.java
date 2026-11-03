package com.puzzlerealm.backend.game.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.event.model.GameStartedEvent;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeRepository;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeReservationRepository;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.DifficultyRuleBook;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class GameSessionServiceRecoveryResponseTest {
    private final GameSessionRepository sessions = mock(GameSessionRepository.class);
    private final PlayerProfileRepository profiles = mock(PlayerProfileRepository.class);
    private final CurrentUserProvider current = mock(CurrentUserProvider.class);
    private final FishRescueChallengeRepository challenges = mock(FishRescueChallengeRepository.class);
    private final FishRescueChallengeReservationRepository reservations = mock(FishRescueChallengeReservationRepository.class);
    private final UUID userId = UUID.randomUUID();
    private final UUID profileId = UUID.randomUUID();
    private final GameSessionServiceImpl service = new GameSessionServiceImpl(sessions, profiles, current,
            mock(ApplicationEventPublisher.class), Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
            mock(GameRoundLifecycleService.class), mock(DifficultyRuleBook.class), List.of(), challenges, reservations, 1);

    @Test void activeSessionHasNoRecoveryState() {
        GameSession session = new GameSession(profileId, GameType.CODEBREAK, Difficulty.EASY, Instant.EPOCH, Instant.EPOCH.plusSeconds(600));
        stubOwner(session);

        var response = service.active();

        assertFalse(response.recovery().available());
        assertNull(response.recovery().sourceRoundId());
        assertEquals(0, response.recovery().recoveriesUsed());
        assertEquals(1, response.recovery().recoveriesRemaining());
        assertNull(response.recovery().challengeId());
        assertFalse(response.recovery().reservationInProgress());
    }

    @Test void recoveryPendingSessionExposesPersistedSourceAndAvailability() {
        GameSession session = new GameSession(profileId, GameType.WORD_SCRAMBLE, Difficulty.EASY, Instant.EPOCH, Instant.EPOCH.plusSeconds(600));
        UUID sourceRound = UUID.randomUUID(); session.offerRecovery(sourceRound);
        stubOwner(session);
        when(challenges.findBySourceRoundId(sourceRound)).thenReturn(Optional.empty());
        when(reservations.findBySourceRoundId(sourceRound)).thenReturn(Optional.empty());

        var response = service.active();

        assertEquals(sourceRound, response.recovery().sourceRoundId());
        assertEquals(true, response.recovery().available());
        assertEquals(0, response.recovery().recoveriesUsed());
        assertEquals(1, response.recovery().recoveriesRemaining());
    }

    @Test void readingAnOverdueSessionDoesNotBypassTimeoutLifecycle() {
        GameSession session = new GameSession(profileId, GameType.CODEBREAK, Difficulty.EASY, Instant.EPOCH, Instant.EPOCH);
        PlayerProfile profile = mock(PlayerProfile.class);
        when(current.userId()).thenReturn(userId); when(profiles.findByUserId(userId)).thenReturn(Optional.of(profile)); when(profile.getId()).thenReturn(profileId);
        when(sessions.findByIdAndPlayerId(session.getId(), profileId)).thenReturn(Optional.of(session));

        var response = service.get(session.getId());

        assertEquals(com.puzzlerealm.backend.game.domain.GameSessionStatus.ACTIVE, response.status());
    }

    private void stubOwner(GameSession session) {
        PlayerProfile profile = mock(PlayerProfile.class);
        when(current.userId()).thenReturn(userId); when(profiles.findByUserId(userId)).thenReturn(Optional.of(profile)); when(profile.getId()).thenReturn(profileId);
        when(sessions.findTopByPlayerIdAndStatusInOrderByStartedAtDesc(profileId, List.of(com.puzzlerealm.backend.game.domain.GameSessionStatus.ACTIVE, com.puzzlerealm.backend.game.domain.GameSessionStatus.RECOVERY_PENDING))).thenReturn(Optional.of(session));
    }
}
