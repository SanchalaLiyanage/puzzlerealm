package com.puzzlerealm.backend.codebreak.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.codebreak.dto.CodebreakGuessRequest;
import com.puzzlerealm.backend.codebreak.entity.CodebreakGuess;
import com.puzzlerealm.backend.codebreak.entity.CodebreakPuzzle;
import com.puzzlerealm.backend.codebreak.repository.CodebreakGuessRepository;
import com.puzzlerealm.backend.codebreak.repository.CodebreakPuzzleRepository;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.event.model.RoundSolvedEvent;
import com.puzzlerealm.backend.game.domain.*;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameRoundRepository;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.game.service.RoundFailureService;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class CodebreakGuessServiceTest {
    private static final Instant NOW = Instant.parse("2026-11-02T10:00:00Z");
    private static final String SECRET = "0123"; // leading zero on purpose

    private final UUID userId = UUID.randomUUID(), playerId = UUID.randomUUID();
    private final GameSessionRepository sessions = mock(GameSessionRepository.class);
    private final GameRoundRepository rounds = mock(GameRoundRepository.class);
    private final CodebreakPuzzleRepository puzzles = mock(CodebreakPuzzleRepository.class);
    private final CodebreakGuessRepository guesses = mock(CodebreakGuessRepository.class);
    private final PlayerProfileRepository profiles = mock(PlayerProfileRepository.class);
    private final CurrentUserProvider current = mock(CurrentUserProvider.class);
    private final RoundFailureService failures = mock(RoundFailureService.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final PlayerProfile profile = mock(PlayerProfile.class);
    private GameSession session;
    private GameRound round;
    private CodebreakGuessService service;

    private void arrange(Difficulty difficulty, Duration roundDuration) {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        session = new GameSession(playerId, GameType.CODEBREAK, difficulty, NOW, NOW.plusSeconds(600));
        round = new GameRound(session.getId(), 1);
        round.activate(NOW, roundDuration);
        when(current.userId()).thenReturn(userId);
        when(profile.getId()).thenReturn(playerId);
        when(profiles.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(sessions.findByIdAndPlayerIdForUpdate(session.getId(), playerId))
                .thenReturn(Optional.of(session));
        when(sessions.findByIdAndPlayerId(session.getId(), playerId)).thenReturn(Optional.of(session));
        when(rounds.findTopByGameSessionIdOrderByRoundNumberDesc(session.getId()))
                .thenReturn(Optional.of(round));
        when(puzzles.findByGameRoundId(round.getId()))
                .thenReturn(Optional.of(new CodebreakPuzzle(round.getId(),
                        SECRET.substring(0, difficulty == Difficulty.EASY ? 3 : 4), NOW)));
        when(guesses.save(any(CodebreakGuess.class))).thenAnswer(i -> i.getArgument(0));
        service = new CodebreakGuessService(sessions, rounds, puzzles, guesses, profiles, current, failures,
                clock, new CodebreakScoringService(), new DifficultyRuleBook(), events);
    }

    private CodebreakGuessRequest guess(String value) {
        return new CodebreakGuessRequest(UUID.randomUUID(), value);
    }

    @Test
    void wrongGuessReturnsExactAndMisplacedFeedbackAndUsesAnAttempt() {
        arrange(Difficulty.MEDIUM, Duration.ofMinutes(2));
        var response = service.submit(session.getId(), guess("0132"));
        assertEquals(2, response.exactMatches());
        assertEquals(2, response.misplacedMatches());
        assertEquals(1, response.attemptNumber());
        assertEquals(GameRoundStatus.ACTIVE, response.roundStatus());
        assertNull(response.completion());
        assertEquals(1, round.getAttemptsUsed());
    }

    @Test
    void correctGuessWithLeadingZeroSolvesAndScoresRound() {
        arrange(Difficulty.MEDIUM, Duration.ofMinutes(2));
        var response = service.submit(session.getId(), guess("0123"));
        assertEquals(GameRoundStatus.SOLVED, response.roundStatus());
        assertNotNull(response.completion());
        assertEquals(200, response.completion().baseScore());
        assertEquals(60, response.completion().attemptBonus());
        assertEquals(session.getScore(), response.completion().totalEarnedScore());
        assertEquals(GameSessionStatus.COMPLETED, session.getStatus());
        verify(events).publishEvent(any(RoundSolvedEvent.class));
        verify(profile).awardExperience(eq((long) response.completion().totalEarnedScore()), any());
    }

    @Test
    void duplicateRequestIdReturnsStoredResultWithoutConsumingAnotherAttempt() {
        arrange(Difficulty.MEDIUM, Duration.ofMinutes(2));
        var request = guess("0132");
        var stored = new CodebreakGuess(round, request.requestId(), "0132", 2, 2, 1, NOW);
        when(guesses.findByRoundIdAndRequestId(round.getId(), request.requestId()))
                .thenReturn(Optional.of(stored));
        var response = service.submit(session.getId(), request);
        assertEquals(request.requestId(), response.requestId());
        assertEquals(0, round.getAttemptsUsed());
        verify(guesses, never()).save(any());
    }

    @Test
    void invalidGuessesAreRejectedWithoutConsumingAnAttempt() {
        arrange(Difficulty.MEDIUM, Duration.ofMinutes(2));
        for (String bad : new String[] { "123", "01234", "0113", "01a3", "    ", "12 3" }) {
            assertThrows(IllegalArgumentException.class, () -> service.submit(session.getId(), guess(bad)),
                    bad);
        }
        assertEquals(0, round.getAttemptsUsed());
    }

    @Test
    void finalWrongGuessHandsOverToRecoveryAwareExhaustion() {
        arrange(Difficulty.EASY, Duration.ofMinutes(3));
        for (int i = 0; i < 7; i++)
            service.submit(session.getId(), guess("456"));
        verify(failures, never()).exhaust(any(), any());
        service.submit(session.getId(), guess("456"));
        verify(failures).exhaust(session.getId(), playerId);
        assertEquals(8, round.getAttemptsUsed());
    }

    @Test
    void guessAfterAttemptLimitIsRejected() {
        arrange(Difficulty.HARD, Duration.ofMinutes(1));
        when(puzzles.findByGameRoundId(round.getId()))
                .thenReturn(Optional.of(new CodebreakPuzzle(round.getId(), "01234", NOW)));
        for (int i = 0; i < 6; i++)
            round.recordAttempt();
        assertThrows(InvalidGameStateException.class, () -> service.submit(session.getId(), guess("56789")));
    }

    @Test
    void bonusAttemptsFromRecoveryExtendTheLimit() {
        arrange(Difficulty.EASY, Duration.ofMinutes(3));
        for (int i = 0; i < 8; i++)
            round.recordAttempt();
        round.grantBonusAttempts(2);
        var roundView = service.round(session.getId());
        assertEquals(10, roundView.maxAttempts());
    }

    @Test
    void guessAtOrAfterDeadlineExpiresRoundInsteadOfBeingAccepted() {
        arrange(Difficulty.MEDIUM, Duration.ZERO);
        assertThrows(InvalidGameStateException.class, () -> service.submit(session.getId(), guess("0123")));
        verify(failures).expire(session.getId(), playerId);
        verify(guesses, never()).save(any());
    }

    @Test
    void guessWhileRecoveryIsPendingIsRejected() {
        arrange(Difficulty.MEDIUM, Duration.ofMinutes(2));
        session.offerRecovery(round.getId());
        assertThrows(InvalidGameStateException.class, () -> service.submit(session.getId(), guess("0123")));
    }

    @Test
    void otherPlayersSessionLooksNonExistent() {
        arrange(Difficulty.MEDIUM, Duration.ofMinutes(2));
        UUID foreignSession = UUID.randomUUID();
        when(sessions.findByIdAndPlayerIdForUpdate(foreignSession, playerId)).thenReturn(Optional.empty());
        when(sessions.findByIdAndPlayerId(foreignSession, playerId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.submit(foreignSession, guess("0123")));
        assertThrows(ResourceNotFoundException.class, () -> service.round(foreignSession));
        assertThrows(ResourceNotFoundException.class, () -> service.history(foreignSession));
    }

    @Test
    void roundViewNeverCarriesTheSecret() {
        arrange(Difficulty.MEDIUM, Duration.ofMinutes(2));
        var view = service.round(session.getId());
        assertEquals(4, view.codeLength());
        assertEquals(7, view.maxAttempts());
        assertFalse(view.toString().contains(SECRET));
    }

    @Test
    void nonCodebreakSessionsAreRejected() {
        arrange(Difficulty.MEDIUM, Duration.ofMinutes(2));
        var wordSession = new GameSession(playerId, GameType.WORD_SCRAMBLE, Difficulty.MEDIUM, NOW,
                NOW.plusSeconds(60));
        when(sessions.findByIdAndPlayerIdForUpdate(wordSession.getId(), playerId))
                .thenReturn(Optional.of(wordSession));
        assertThrows(InvalidGameStateException.class,
                () -> service.submit(wordSession.getId(), guess("0123")));
    }
}
