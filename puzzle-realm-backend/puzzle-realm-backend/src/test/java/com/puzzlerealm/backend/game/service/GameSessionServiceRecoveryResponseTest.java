package com.puzzlerealm.backend.game.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.service.CurrentPlayer;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.DifficultyRuleBook;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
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
    private final CurrentPlayer player = mock(CurrentPlayer.class);
    private final RecoveryStatusSource recoveryStatus = mock(RecoveryStatusSource.class);
    private final UUID profileId = UUID.randomUUID();
    private final GameSessionServiceImpl service = new GameSessionServiceImpl(sessions, player,
            mock(ApplicationEventPublisher.class), Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
            mock(GameRoundLifecycleService.class), mock(RoundFailureService.class),
            mock(DifficultyRuleBook.class),
            List.of(), recoveryStatus, 1);

    @Test
    void activeSessionHasNoRecoveryState() {
        GameSession session = new GameSession(profileId, GameType.CODEBREAK, Difficulty.EASY, Instant.EPOCH,
                Instant.EPOCH.plusSeconds(600));
        stubActive(session);

        var response = service.active();

        assertFalse(response.recovery().available());
        assertNull(response.recovery().sourceRoundId());
        assertEquals(0, response.recovery().recoveriesUsed());
        assertEquals(1, response.recovery().recoveriesRemaining());
        assertNull(response.recovery().challengeId());
        assertFalse(response.recovery().reservationInProgress());
    }

    @Test
    void recoveryPendingSessionExposesPersistedSourceAndAvailability() {
        GameSession session = new GameSession(profileId, GameType.WORD_SCRAMBLE, Difficulty.EASY,
                Instant.EPOCH, Instant.EPOCH.plusSeconds(600));
        UUID sourceRound = UUID.randomUUID();
        session.offerRecovery(sourceRound);
        stubActive(session);
        when(recoveryStatus.forSourceRound(sourceRound)).thenReturn(RecoveryStatusSource.Snapshot.none());

        var response = service.active();

        assertEquals(sourceRound, response.recovery().sourceRoundId());
        assertTrue(response.recovery().available());
        assertEquals(0, response.recovery().recoveriesUsed());
        assertEquals(1, response.recovery().recoveriesRemaining());
    }

    @Test
    void recoveryIsNotOfferedWhileAReservationIsInProgress() {
        GameSession session = new GameSession(profileId, GameType.CODEBREAK, Difficulty.EASY, Instant.EPOCH,
                Instant.EPOCH.plusSeconds(600));
        UUID sourceRound = UUID.randomUUID();
        session.offerRecovery(sourceRound);
        stubActive(session);
        when(recoveryStatus.forSourceRound(sourceRound))
                .thenReturn(new RecoveryStatusSource.Snapshot(null, null, true));

        var response = service.active();

        assertFalse(response.recovery().available());
        assertTrue(response.recovery().reservationInProgress());
    }

    @Test
    void readingAnOverdueSessionDoesNotBypassTimeoutLifecycle() {
        GameSession session = new GameSession(profileId, GameType.CODEBREAK, Difficulty.EASY, Instant.EPOCH,
                Instant.EPOCH);
        when(player.id()).thenReturn(profileId);
        when(sessions.findByIdAndPlayerId(session.getId(), profileId)).thenReturn(Optional.of(session));

        var response = service.get(session.getId());

        assertEquals(GameSessionStatus.ACTIVE, response.status());
    }

    private void stubActive(GameSession session) {
        when(player.id()).thenReturn(profileId);
        when(sessions.findTopByPlayerIdAndStatusInOrderByStartedAtDesc(profileId,
                List.of(GameSessionStatus.ACTIVE, GameSessionStatus.RECOVERY_PENDING)))
                .thenReturn(Optional.of(session));
    }
}
