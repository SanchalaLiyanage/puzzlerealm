package com.puzzlerealm.backend.game.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.service.CurrentPlayer;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.game.domain.DifficultyRuleBook;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.entity.GameRound;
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

/** The timeout use case must always run under the player profile id, never the account id. */
class GameSessionTimeoutTest {
    private final UUID profileId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();
    private final UUID sessionId = UUID.randomUUID();
    private final GameSessionRepository sessions = mock(GameSessionRepository.class);
    private final CurrentPlayer player = mock(CurrentPlayer.class);
    private final RoundFailureService failures = mock(RoundFailureService.class);
    private final GameSessionServiceImpl service = new GameSessionServiceImpl(sessions, player,
            mock(ApplicationEventPublisher.class), Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
            mock(GameRoundLifecycleService.class), failures, mock(DifficultyRuleBook.class), List.of(),
            mock(RecoveryStatusSource.class), 1);

    @Test
    void timeoutUsesPlayerProfileIdForOwnership() {
        GameRound round = mock(GameRound.class);
        GameSession session = mock(GameSession.class);
        when(player.id()).thenReturn(profileId);
        when(failures.expire(sessionId, profileId)).thenReturn(round);
        when(sessions.findByIdAndPlayerId(sessionId, profileId)).thenReturn(Optional.of(session));
        when(session.getStatus()).thenReturn(GameSessionStatus.ACTIVE);
        when(round.getStatus()).thenReturn(GameRoundStatus.ACTIVE);

        var response = service.timeout(sessionId);

        verify(failures).expire(sessionId, profileId);
        verify(failures, never()).expire(sessionId, accountId);
        assertEquals(GameSessionStatus.ACTIVE, response.sessionStatus());
    }

    @Test
    void ownershipFailureFromFailureServiceIsPropagated() {
        when(player.id()).thenReturn(profileId);
        when(failures.expire(sessionId, profileId))
                .thenThrow(new ResourceNotFoundException("Game session was not found"));

        assertThrows(ResourceNotFoundException.class, () -> service.timeout(sessionId));
    }

    @Test
    void missingPlayerProfileStopsBeforeAnyStateChange() {
        when(player.id()).thenThrow(new ResourceNotFoundException("Player profile was not found"));

        assertThrows(ResourceNotFoundException.class, () -> service.timeout(sessionId));
        org.mockito.Mockito.verifyNoInteractions(failures);
    }
}
