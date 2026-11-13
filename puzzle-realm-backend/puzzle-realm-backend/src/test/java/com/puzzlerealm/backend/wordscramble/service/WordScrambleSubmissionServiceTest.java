package com.puzzlerealm.backend.wordscramble.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.event.model.RecoveryOfferedEvent;
import com.puzzlerealm.backend.event.model.RoundExpiredEvent;
import com.puzzlerealm.backend.event.model.RoundFailedEvent;
import com.puzzlerealm.backend.event.model.RoundSolvedEvent;
import com.puzzlerealm.backend.event.model.WordScrambleAnswerSubmittedEvent;
import com.puzzlerealm.backend.fishrescue.service.FishRescueEligibilityService;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.entity.RecoveryContinuationTransition;
import com.puzzlerealm.backend.game.repository.GameRoundRepository;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.game.service.GameRoundCompletionService;
import com.puzzlerealm.backend.game.service.RoundFailureService;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import com.puzzlerealm.backend.wordscramble.config.WordScrambleProperties;
import com.puzzlerealm.backend.wordscramble.dto.WordScrambleRoundResponse;
import com.puzzlerealm.backend.wordscramble.dto.WordScrambleSubmission;
import com.puzzlerealm.backend.wordscramble.entity.WordScrambleAttempt;
import com.puzzlerealm.backend.wordscramble.entity.WordScramblePuzzle;
import com.puzzlerealm.backend.wordscramble.repository.WordScrambleAttemptRepository;
import com.puzzlerealm.backend.wordscramble.repository.WordScramblePuzzleRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** Uses the real session/round entities and the real shared failure service; only persistence is faked. */
class WordScrambleSubmissionServiceTest {
    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");
    private static final String ANSWER = "kite";

    private final GameSessionRepository sessions = mock(GameSessionRepository.class);
    private final GameRoundRepository rounds = mock(GameRoundRepository.class);
    private final WordScramblePuzzleRepository puzzles = mock(WordScramblePuzzleRepository.class);
    private final WordScrambleAttemptRepository attempts = mock(WordScrambleAttemptRepository.class);
    private final PlayerProfileRepository profiles = mock(PlayerProfileRepository.class);
    private final CurrentUserProvider current = mock(CurrentUserProvider.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final PlayerProfile profile = mock(PlayerProfile.class);
    private final List<WordScrambleAttempt> stored = new ArrayList<>();
    private final MutableClock clock = new MutableClock(START);
    private final UUID userId = UUID.randomUUID();
    private final UUID playerId = UUID.randomUUID();

    private GameSession session;
    private GameRound round;
    private WordScrambleSubmissionService service;

    @BeforeEach
    void setUp() {
        build(1);
    }

    private void build(int maxRecoveries) {
        org.mockito.Mockito.reset(sessions, rounds, puzzles, attempts, profiles, current, events, profile);
        stored.clear();
        clock.set(START);
        session = new GameSession(playerId, GameType.WORD_SCRAMBLE, Difficulty.EASY, START,
                START.plusSeconds(120));
        round = new GameRound(session.getId(), 1);
        round.activate(START, Duration.ofSeconds(120));
        when(current.userId()).thenReturn(userId);
        when(profiles.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(profile.getId()).thenReturn(playerId);
        when(sessions.findByIdAndPlayerIdForUpdate(session.getId(), playerId))
                .thenReturn(Optional.of(session));
        when(sessions.findByIdAndPlayerId(session.getId(), playerId)).thenReturn(Optional.of(session));
        when(rounds.findTopByGameSessionIdOrderByRoundNumberDesc(session.getId()))
                .thenReturn(Optional.of(round));
        when(puzzles.findByGameRoundId(round.getId())).thenReturn(
                Optional.of(new WordScramblePuzzle(round.getId(), ANSWER, "tkei", Difficulty.EASY, START)));
        when(attempts.save(any())).thenAnswer(invocation -> {
            stored.add(invocation.getArgument(0));
            return invocation.getArgument(0);
        });
        when(attempts.findByRoundIdAndRequestId(any(), any())).thenAnswer(invocation -> stored.stream()
                .filter(a -> a.getRequestId().equals(invocation.getArgument(1))).findFirst());
        when(attempts.findByRoundIdOrderByAttemptNumberAsc(any()))
                .thenAnswer(invocation -> List.copyOf(stored));
        var failures = new RoundFailureService(sessions, rounds, clock, events,
                new FishRescueEligibilityService(maxRecoveries));
        service = new WordScrambleSubmissionService(sessions, rounds, puzzles, attempts, profiles, current,
                failures, new GameRoundCompletionService(),
                new WordScrambleScoringService(), new WordScrambleProperties(null, null, null), events,
                clock);
    }

    // ---- correctness and rewards -------------------------------------------------------------------------------------------

    @Test
    void correctAnswerSolvesTheRoundAndRewardsExactlyOnce() {
        clock.set(START.plusSeconds(20));
        var result = service.submit(session.getId(), submission(" KiTe "));

        assertTrue(result.correct());
        assertEquals(GameRoundStatus.SOLVED, round.getStatus());
        assertEquals(GameSessionStatus.COMPLETED, session.getStatus());
        // base 100 + 4 unused attempts * 10 + 100 seconds left
        assertEquals(240, round.getEarnedScore());
        assertEquals(240, session.getScore());
        assertEquals(240, result.completion().totalEarnedScore());
        assertEquals(100, result.completion().timeBonus());
        verify(profile).awardExperience(240, clock.instant());
        assertEquals(1, published(RoundSolvedEvent.class).size());
        assertEquals(240, published(RoundSolvedEvent.class).get(0).earnedScore());
        assertTrue(published(WordScrambleAnswerSubmittedEvent.class).get(0).correct());
    }

    @Test
    void secondCorrectAnswerAfterTheRoundIsSolvedIsRejectedAndNeverRewardsAgain() {
        service.submit(session.getId(), submission(ANSWER));
        assertThrows(InvalidGameStateException.class,
                () -> service.submit(session.getId(), submission(ANSWER)));

        assertEquals(1, published(RoundSolvedEvent.class).size());
        verify(profile, org.mockito.Mockito.times(1)).awardExperience(org.mockito.ArgumentMatchers.eq(260L),
                any()); // 100 base + 40 + 120s, granted once
        assertEquals(1, stored.size());
    }

    @Test
    void replayingTheSameRequestIsIdempotentAndEmitsNoNewEvents() {
        UUID request = UUID.randomUUID();
        var first = service.submit(session.getId(), new WordScrambleSubmission(request, ANSWER));
        int eventCount = allEvents().size();
        var replay = service.submit(session.getId(), new WordScrambleSubmission(request, " KITE"));

        assertEquals(first.attemptNumber(), replay.attemptNumber());
        assertTrue(replay.correct());
        assertNotNull(replay.completion());
        assertEquals(1, stored.size());
        assertEquals(eventCount, allEvents().size());
        assertEquals(1, published(RoundSolvedEvent.class).size());
    }

    @Test
    void reusingARequestIdWithADifferentAnswerIsRejected() {
        UUID request = UUID.randomUUID();
        service.submit(session.getId(), new WordScrambleSubmission(request, "bird"));
        assertThrows(IllegalArgumentException.class,
                () -> service.submit(session.getId(), new WordScrambleSubmission(request, "gold")));
        assertEquals(1, stored.size());
    }

    @Test
    void wrongAnswerConsumesOneAttemptButNoLifeAndPersistsTheNormalisedText() {
        var result = service.submit(session.getId(), submission("  BIRD "));

        assertFalse(result.correct());
        assertEquals(1, result.attemptNumber());
        assertEquals(4, result.attemptsRemaining());
        assertNull(result.completion());
        assertEquals("bird", stored.get(0).getSubmittedAnswer());
        assertEquals(GameRoundStatus.ACTIVE, round.getStatus());
        assertEquals(3, session.getRemainingLives());
        assertEquals(0, session.getScore());
        assertFalse(published(WordScrambleAnswerSubmittedEvent.class).get(0).correct());
        verify(profile, never()).awardExperience(org.mockito.ArgumentMatchers.anyLong(), any());
    }

    // ---- validation --------------------------------------------------------------------------------------------------------

    @Test
    void malformedAnswersAreRejectedWithoutConsumingAnAttempt() {
        for (String bad : new String[] { "  ", "ki te", "kite!", "k1te", "kit", "kites" }) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.submit(session.getId(), submission(bad)), bad);
        }
        assertEquals(0, round.getAttemptsUsed());
        assertTrue(stored.isEmpty());
    }

    @Test
    void onlyWordScrambleSessionsAreAccepted() {
        GameSession other = new GameSession(playerId, GameType.CODEBREAK, Difficulty.EASY, START,
                START.plusSeconds(60));
        when(sessions.findByIdAndPlayerIdForUpdate(other.getId(), playerId)).thenReturn(Optional.of(other));
        assertThrows(InvalidGameStateException.class,
                () -> service.submit(other.getId(), submission(ANSWER)));
    }

    // ---- ownership ---------------------------------------------------------------------------------------------------------

    @Test
    void sessionsBelongingToAnotherPlayerLookLikeTheyDoNotExist() {
        UUID foreign = UUID.randomUUID();
        when(sessions.findByIdAndPlayerIdForUpdate(foreign, playerId)).thenReturn(Optional.empty());
        when(sessions.findByIdAndPlayerId(foreign, playerId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.submit(foreign, submission(ANSWER)));
        assertThrows(ResourceNotFoundException.class, () -> service.currentRound(foreign));
        assertThrows(ResourceNotFoundException.class, () -> service.history(foreign));
        verify(sessions).findByIdAndPlayerIdForUpdate(foreign, playerId); // owner comes from the authenticated principal
    }

    // ---- deadline ----------------------------------------------------------------------------------------------------------

    @Test
    void answerOneNanosecondBeforeTheDeadlineIsAccepted() {
        clock.set(START.plusSeconds(120).minusNanos(1));
        assertTrue(service.submit(session.getId(), submission(ANSWER)).correct());
    }

    @Test
    void answerExactlyAtTheDeadlineExpiresTheRoundAndOffersFishRescue() {
        clock.set(START.plusSeconds(120));
        assertThrows(InvalidGameStateException.class,
                () -> service.submit(session.getId(), submission(ANSWER)));

        assertEquals(GameRoundStatus.EXPIRED, round.getStatus());
        assertEquals(GameSessionStatus.RECOVERY_PENDING, session.getStatus());
        assertEquals(2, session.getRemainingLives());
        assertTrue(stored.isEmpty());
        assertEquals(0, round.getAttemptsUsed());
        assertEquals(1, published(RoundExpiredEvent.class).size());
        assertEquals(1, published(RecoveryOfferedEvent.class).size());
    }

    @Test
    void repeatedLateAnswersDoNotLoseASecondLife() {
        clock.set(START.plusSeconds(500));
        assertThrows(InvalidGameStateException.class,
                () -> service.submit(session.getId(), submission(ANSWER)));
        assertThrows(InvalidGameStateException.class,
                () -> service.submit(session.getId(), submission(ANSWER)));
        assertEquals(2, session.getRemainingLives());
        assertEquals(1, published(RoundExpiredEvent.class).size());
    }

    // ---- exhaustion and recovery -------------------------------------------------------------------------------------------

    @Test
    void lastWrongAttemptHandsOverToFishRescueInsteadOfEndingTheGame() {
        wrongAnswers(5);

        assertEquals(GameRoundStatus.EXPIRED, round.getStatus());
        assertEquals(GameSessionStatus.RECOVERY_PENDING, session.getStatus());
        assertTrue(round.isAttemptsExhausted());
        assertTrue(round.isRecoveryAvailable());
        assertEquals(2, session.getRemainingLives());
        assertEquals(1, published(RecoveryOfferedEvent.class).size());
        assertTrue(published(RoundFailedEvent.class).isEmpty());
        assertThrows(InvalidGameStateException.class,
                () -> service.submit(session.getId(), submission("gift")));
    }

    @Test
    void exhaustionWithoutRecoveryAllowanceEndsTheRoundAndSession() {
        build(0);
        wrongAnswers(5);

        assertEquals(GameRoundStatus.FAILED, round.getStatus());
        assertEquals(GameSessionStatus.FAILED, session.getStatus());
        assertEquals(1, published(RoundFailedEvent.class).size());
        assertTrue(published(RecoveryOfferedEvent.class).isEmpty());
    }

    @Test
    void successfulRescueRestoresTheSamePuzzleWithBonusAttemptsAndPreviousHistory() {
        wrongAnswers(5);
        String scrambledBefore = service.currentRound(session.getId()).scrambledLetters();
        clock.set(START.plusSeconds(200));
        RecoveryContinuationTransition.resume(session, round, clock.instant(), Duration.ofSeconds(60),
                Duration.ofMinutes(5), 2);

        WordScrambleRoundResponse resumed = service.currentRound(session.getId());
        assertEquals(scrambledBefore, resumed.scrambledLetters());
        assertEquals(GameRoundStatus.ACTIVE, resumed.status());
        assertEquals(7, resumed.maxAttempts());
        assertEquals(5, resumed.attemptsUsed());
        assertEquals(2, resumed.remainingAttempts());
        assertEquals(clock.instant().plusSeconds(60), resumed.deadlineAt());
        assertEquals(5, service.history(session.getId()).size());

        clock.set(clock.instant().plusSeconds(10));
        var win = service.submit(session.getId(), submission(ANSWER));
        assertTrue(win.correct());
        assertEquals(6, win.attemptNumber());
        assertEquals(1, win.attemptsRemaining());
        assertEquals(100 + 10 + 50, win.completion().totalEarnedScore());
    }

    @Test
    void secondExhaustionAfterTheOneAllowedRecoveryEndsTheGame() {
        wrongAnswers(5);
        RecoveryContinuationTransition.resume(session, round, clock.instant(), Duration.ofSeconds(60),
                Duration.ofMinutes(5), 2);
        wrongAnswers(2);

        assertEquals(GameRoundStatus.FAILED, round.getStatus());
        assertEquals(GameSessionStatus.FAILED, session.getStatus());
        assertEquals(1, published(RoundFailedEvent.class).size());
    }

    // ---- no answer leakage -------------------------------------------------------------------------------------------------

    @Test
    void activeAndRecoveryPendingRoundsNeverRevealTheAnswer() {
        WordScrambleRoundResponse active = service.currentRound(session.getId());
        assertNull(active.revealedAnswer());
        assertNull(active.completion());
        assertEquals(4, active.wordLength());
        assertEquals(ANSWER.length(), active.scrambledLetters().length());

        wrongAnswers(5);
        WordScrambleRoundResponse pending = service.currentRound(session.getId());
        assertEquals(GameSessionStatus.RECOVERY_PENDING, session.getStatus());
        assertNull(pending.revealedAnswer());
    }

    @Test
    void answerIsRevealedOnlyOnceTheGameIsOver() {
        service.submit(session.getId(), submission(ANSWER));
        assertEquals(ANSWER, service.currentRound(session.getId()).revealedAnswer());
        assertNotNull(service.currentRound(session.getId()).completion());

        build(0);
        wrongAnswers(5);
        assertEquals(ANSWER, service.currentRound(session.getId()).revealedAnswer());
    }

    @Test
    void noResponseRecordExposesAnAnswerFieldOtherThanTheTerminalReveal() {
        for (var component : WordScrambleRoundResponse.class.getRecordComponents()) {
            assertTrue(!component.getName().toLowerCase().contains("answer")
                    || component.getName().equals("revealedAnswer"), component.getName());
        }
        for (var component : com.puzzlerealm.backend.wordscramble.dto.WordScrambleSubmissionResult.class
                .getRecordComponents()) {
            assertTrue(!component.getName().equals("answer") && !component.getName().equals("expected"),
                    component.getName());
        }
    }

    // ---- helpers -----------------------------------------------------------------------------------------------------------

    private void wrongAnswers(int count) {
        String[] wrong = { "bird", "gift", "gold", "milk", "farm", "duck", "wall" };
        for (int i = 0; i < count; i++)
            service.submit(session.getId(), submission(wrong[(round.getAttemptsUsed()) % wrong.length]));
    }

    private static WordScrambleSubmission submission(String answer) {
        return new WordScrambleSubmission(UUID.randomUUID(), answer);
    }

    private List<Object> allEvents() {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(events, org.mockito.Mockito.atLeast(0)).publishEvent(captor.capture());
        return captor.getAllValues();
    }

    private <T> List<T> published(Class<T> type) {
        return allEvents().stream().filter(type::isInstance).map(type::cast).toList();
    }

    /** Minimal settable clock so tests can sit exactly on, before and after the persisted deadline. */
    static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            now = start;
        }

        void set(Instant instant) {
            now = instant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
