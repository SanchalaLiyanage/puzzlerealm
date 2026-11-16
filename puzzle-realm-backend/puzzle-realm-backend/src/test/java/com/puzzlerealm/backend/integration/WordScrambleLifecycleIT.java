package com.puzzlerealm.backend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.auth.repository.PlayerRepository;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher.DispatchedDomainEvent;
import com.puzzlerealm.backend.fishgame.client.FishGameApiClient;
import com.puzzlerealm.backend.fishgame.domain.FishGamePuzzle;
import com.puzzlerealm.backend.fishgame.exception.FishGameProviderException;
import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.Answer;
import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.Start;
import com.puzzlerealm.backend.fishrescue.service.FishRescueChallengeService;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.dto.StartGameRequest;
import com.puzzlerealm.backend.game.service.GameSessionService;
import com.puzzlerealm.backend.game.service.RoundFailureService;
import com.puzzlerealm.backend.security.AuthenticatedUser;
import com.puzzlerealm.backend.statistics.service.PlayerStatisticsService;
import com.puzzlerealm.backend.wordscramble.dto.WordScrambleSubmission;
import com.puzzlerealm.backend.wordscramble.service.WordScrambleSubmissionService;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * End-to-end Word Scramble lifecycle against real PostgreSQL (real Flyway schema, Hibernate validation, row locks,
 * transactional outbox and Fish Rescue persistence); only the external Fish API is replaced.
 *
 * <p>Database selection and cleanup: see {@link IntegrationFixtures}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = "app.outbox.fixed-delay=PT1H")
class WordScrambleLifecycleIT {
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        IntegrationFixtures.database(registry);
    }

    @Autowired
    GameSessionService games;
    @Autowired
    WordScrambleSubmissionService wordScramble;
    @Autowired
    RoundFailureService failures;
    @Autowired
    FishRescueChallengeService fishRescue;
    @Autowired
    DomainEventDispatcher dispatcher;
    @Autowired
    PlayerStatisticsService statistics;
    @Autowired
    ApplicationEventPublisher publisher;
    @Autowired
    PlayerRepository players;
    @Autowired
    JdbcTemplate jdbc;
    @MockBean
    FishGameApiClient fishApi;

    private UUID userId;
    private UUID playerId;

    @BeforeEach
    void signIn() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        Player player = players.save(new Player("it_" + suffix + "@example.test", "it_" + suffix,
                "$2a$10$notARealHashNotARealHashNotARealHashNotARealHashNotARea", Instant.now()));
        userId = player.getUserId();
        playerId = player.getId();
        authenticate();
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
        IntegrationFixtures.purgeUsers(jdbc, "it\\_%@example.test");
    }

    // ------------------------------------------------------------------------------------------------------------------------

    @Test
    void fullWinFlowPersistsStateAndFeedsStatisticsExactlyOnce() {
        UUID sessionId = start(Difficulty.EASY);
        String answer = answerOf(sessionId);

        var round = wordScramble.currentRound(sessionId);
        assertNotEquals(answer, round.scrambledLetters());
        assertNull(round.revealedAnswer());
        assertEquals(5, round.maxAttempts());
        assertEquals(sorted(answer), sorted(round.scrambledLetters()));
        long seconds = java.time.Duration.between(round.serverTime(), round.deadlineAt()).toSeconds();
        assertTrue(seconds >= 118 && seconds <= 120, "EASY lasts 120 s, was " + seconds);

        var wrong = wordScramble.submit(sessionId, submission(wrongGuess(answer)));
        assertEquals(false, wrong.correct());
        assertEquals(4, wrong.attemptsRemaining());
        assertEquals(1, wordScramble.currentRound(sessionId).attemptsUsed()); // state survives a "refresh"
        assertEquals(1, wordScramble.history(sessionId).size());

        var win = wordScramble.submit(sessionId, submission(answer));
        assertTrue(win.correct());
        assertEquals(GameRoundStatus.SOLVED, win.roundStatus());
        int earned = win.completion().totalEarnedScore();
        assertTrue(earned >= 100 + 30);
        assertEquals(earned, games.get(sessionId).score());
        assertEquals(GameSessionStatus.COMPLETED, games.get(sessionId).status());
        assertEquals(answer, wordScramble.currentRound(sessionId).revealedAnswer());
        assertEquals(1L, outboxCount(sessionId, "ROUND_ACTIVATED"));
        assertEquals(2L, outboxCount(sessionId, "WORD_SCRAMBLE_ANSWER_SUBMITTED"));
        assertEquals(1L, outboxCount(sessionId, "ROUND_SOLVED"));

        dispatcher.dispatch();
        dispatcher.dispatch();
        var stats = statistics.mine();
        assertEquals(1, stats.gamesPlayed());
        assertEquals(1, stats.gamesWon());
        assertEquals(earned, stats.totalScore());

        // At-least-once delivery: replaying an already-consumed event must not double count.
        var delivered = jdbc.queryForMap(
                "select id, event_type, payload from domain_event_outbox where aggregate_id = ? and event_type = 'ROUND_SOLVED'",
                sessionId);
        publisher.publishEvent(new DispatchedDomainEvent((UUID) delivered.get("id"), "ROUND_SOLVED",
                (String) delivered.get("payload")));
        assertEquals(1, statistics.mine().gamesWon());
        assertEquals(earned, statistics.mine().totalScore());
    }

    @Test
    void concurrentCorrectAnswersAreSerialisedAndRewardedOnce() throws Exception {
        UUID sessionId = start(Difficulty.EASY);
        String answer = answerOf(sessionId);

        List<Object> outcomes = runConcurrently(8, i -> wordScramble.submit(sessionId, submission(answer)));

        assertEquals(1, outcomes.stream().filter(
                o -> o instanceof com.puzzlerealm.backend.wordscramble.dto.WordScrambleSubmissionResult)
                .count(), outcomes.toString());
        assertEquals(7, outcomes.stream().filter(o -> o instanceof InvalidGameStateException).count(),
                outcomes.toString());
        assertEquals(1L, jdbc.queryForObject(
                "select count(*) from attempts a join game_rounds r on r.id=a.round_id where a.kind = 'WORD_SCRAMBLE' and r.game_session_id = ?",
                Long.class, sessionId));
        assertEquals(1L, outboxCount(sessionId, "ROUND_SOLVED"));
        assertEquals(games.get(sessionId).score(), jdbc.queryForObject(
                "select earned_score from game_rounds where game_session_id = ?", Integer.class, sessionId));
        assertEquals(games.get(sessionId).score(),
                (int) players.findById(playerId).orElseThrow().getExperiencePoints());
    }

    @Test
    void concurrentRetriesOfOneRequestIdCreateASingleAttempt() throws Exception {
        UUID sessionId = start(Difficulty.EASY);
        String wrong = wrongGuess(answerOf(sessionId));
        UUID request = UUID.randomUUID();

        List<Object> outcomes = runConcurrently(8,
                i -> wordScramble.submit(sessionId, new WordScrambleSubmission(request, wrong)));

        assertTrue(outcomes.stream().allMatch(
                o -> o instanceof com.puzzlerealm.backend.wordscramble.dto.WordScrambleSubmissionResult r
                        && r.attemptNumber() == 1),
                outcomes.toString());
        assertEquals(1, wordScramble.currentRound(sessionId).attemptsUsed());
    }

    @Test
    void timeoutRacingWithSubmissionsExpiresTheRoundOnceAndLosesOneLife() throws Exception {
        UUID sessionId = start(Difficulty.EASY);
        String answer = answerOf(sessionId);
        jdbc.update(
                "update game_rounds set deadline_at = now() - interval '1 second' where game_session_id = ?",
                sessionId);

        runConcurrently(8, i -> i % 2 == 0 ? wordScramble.submit(sessionId, submission(answer))
                : failures.expire(sessionId, playerId));

        var session = games.get(sessionId);
        assertEquals(GameSessionStatus.RECOVERY_PENDING, session.status());
        assertEquals(2, session.remainingLives());
        assertEquals(GameRoundStatus.EXPIRED, wordScramble.currentRound(sessionId).status());
        assertEquals(1L, outboxCount(sessionId, "ROUND_EXPIRED"));
        assertEquals(1L, outboxCount(sessionId, "RECOVERY_OFFERED"));
        assertEquals(0L, jdbc.queryForObject(
                "select count(*) from attempts a join game_rounds r on r.id=a.round_id where a.kind = 'WORD_SCRAMBLE' and r.game_session_id = ?",
                Long.class, sessionId));
        assertNull(wordScramble.currentRound(sessionId).revealedAnswer());
    }

    @Test
    void exhaustedAttemptsOfferFishRescueAndASuccessfulRescueRestoresTheSamePuzzle() {
        UUID sessionId = start(Difficulty.MEDIUM);
        String answer = answerOf(sessionId);
        String scrambled = wordScramble.currentRound(sessionId).scrambledLetters();
        for (int i = 0; i < 4; i++)
            wordScramble.submit(sessionId, submission(wrongGuess(answer)));

        var pending = games.get(sessionId);
        assertEquals(GameSessionStatus.RECOVERY_PENDING, pending.status());
        assertTrue(pending.recovery().available());
        assertNull(wordScramble.currentRound(sessionId).revealedAnswer());
        assertThrows(InvalidGameStateException.class,
                () -> wordScramble.submit(sessionId, submission(answer)));

        when(fishApi.retrievePuzzle())
                .thenReturn(new FishGamePuzzle(URI.create("https://example.test/fish.png"), 3, 2));
        var challenge = fishRescue.start(new Start(sessionId));
        int expected = jdbc.queryForObject(
                "select expected_fish_count from challenges where id = ?", Integer.class,
                challenge.challengeId());
        var granted = fishRescue.answer(challenge.challengeId(), new Answer(UUID.randomUUID(), expected));
        assertTrue(granted.recoveryGranted());
        assertThrows(InvalidGameStateException.class,
                () -> fishRescue.answer(challenge.challengeId(), new Answer(UUID.randomUUID(), expected)));

        var resumed = wordScramble.currentRound(sessionId);
        assertEquals(scrambled, resumed.scrambledLetters());
        assertEquals(GameRoundStatus.ACTIVE, resumed.status());
        assertEquals(6, resumed.maxAttempts());
        assertEquals(4, resumed.attemptsUsed());
        assertEquals(4, wordScramble.history(sessionId).size());
        assertEquals(GameSessionStatus.ACTIVE, games.get(sessionId).status());
        assertEquals(1, games.get(sessionId).recovery().recoveriesUsed());

        var win = wordScramble.submit(sessionId, submission(answer));
        assertTrue(win.correct());
        assertEquals(5, win.attemptNumber());
        assertEquals(1L, outboxCount(sessionId, "RECOVERY_GRANTED"));
        assertEquals(1L, outboxCount(sessionId, "ROUND_SOLVED"));
    }

    @Test
    void wrongFishCountEndsTheGameAndRevealsTheAnswer() {
        UUID sessionId = start(Difficulty.HARD);
        String answer = answerOf(sessionId);
        for (int i = 0; i < 3; i++)
            wordScramble.submit(sessionId, submission(wrongGuess(answer)));
        when(fishApi.retrievePuzzle())
                .thenReturn(new FishGamePuzzle(URI.create("https://example.test/fish.png"), 3, 2));
        var challenge = fishRescue.start(new Start(sessionId));
        int expected = jdbc.queryForObject(
                "select expected_fish_count from challenges where id = ?", Integer.class,
                challenge.challengeId());

        var result = fishRescue.answer(challenge.challengeId(), new Answer(UUID.randomUUID(), expected + 1));

        assertEquals(false, result.recoveryGranted());
        assertEquals(GameSessionStatus.FAILED, games.get(sessionId).status());
        var round = wordScramble.currentRound(sessionId);
        assertEquals(GameRoundStatus.FAILED, round.status());
        assertEquals(answer, round.revealedAnswer());
        assertEquals(1L, outboxCount(sessionId, "ROUND_FAILED"));
        dispatcher.dispatch();
        assertEquals(1, statistics.mine().gamesLost());
    }

    @Test
    void fishApiOutageLeavesTheGameRecoverableAndARetrySucceeds() {
        UUID sessionId = start(Difficulty.EASY);
        String answer = answerOf(sessionId);
        for (int i = 0; i < 5; i++)
            wordScramble.submit(sessionId, submission(wrongGuess(answer)));
        when(fishApi.retrievePuzzle()).thenThrow(new FishGameProviderException("timeout"));

        assertThrows(FishGameProviderException.class, () -> fishRescue.start(new Start(sessionId)));
        assertEquals(GameSessionStatus.RECOVERY_PENDING, games.get(sessionId).status());
        // A failed provider call leaves a retryable reservation, never an issued challenge.
        assertEquals(0L, jdbc.queryForObject(
                "select count(*) from challenges where game_session_id = ? and status not in ('RESERVED','PROVIDER_FAILED')",
                Long.class, sessionId));
        assertEquals(1L, jdbc.queryForObject(
                "select count(*) from challenges where game_session_id = ? and status = 'PROVIDER_FAILED'",
                Long.class, sessionId));

        org.mockito.Mockito.doReturn(new FishGamePuzzle(URI.create("https://example.test/fish.png"), 2, 1))
                .when(fishApi).retrievePuzzle();
        assertNotNull(fishRescue.start(new Start(sessionId)).challengeId());
    }

    @Test
    void anotherPlayerCannotReadOrAnswerMySession() {
        UUID sessionId = start(Difficulty.EASY);
        String answer = answerOf(sessionId);
        signIn(); // a second, different authenticated player
        assertThrows(com.puzzlerealm.backend.common.exception.ResourceNotFoundException.class,
                () -> wordScramble.currentRound(sessionId));
        assertThrows(com.puzzlerealm.backend.common.exception.ResourceNotFoundException.class,
                () -> wordScramble.submit(sessionId, submission(answer)));
    }

    // ------------------------------------------------------------------------------------------------------------------------

    private UUID start(Difficulty difficulty) {
        return games.start(new StartGameRequest(GameType.WORD_SCRAMBLE, difficulty)).id();
    }

    private String answerOf(UUID sessionId) {
        return jdbc.queryForObject(
                "select r.puzzle ->> 'answer' from game_rounds r where r.game_session_id = ?",
                String.class, sessionId);
    }

    private long outboxCount(UUID sessionId, String type) {
        return jdbc.queryForObject(
                "select count(*) from domain_event_outbox where aggregate_id = ? and event_type = ?",
                Long.class, sessionId, type);
    }

    private static WordScrambleSubmission submission(String answer) {
        return new WordScrambleSubmission(UUID.randomUUID(), answer);
    }

    private static String wrongGuess(String answer) {
        char first = answer.charAt(0) == 'z' ? 'q' : 'z';
        return first + answer.substring(1);
    }

    private static String sorted(String value) {
        char[] c = value.toCharArray();
        java.util.Arrays.sort(c);
        return new String(c);
    }

    private void authenticate() {
        var principal = new AuthenticatedUser(userId, "it@example.test", "x", true, List.of());
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    /** Runs {@code count} tasks at the same instant on separate threads, each authenticated as the current player. */
    private List<Object> runConcurrently(int count, ThrowingIntFunction task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(count);
        CountDownLatch ready = new CountDownLatch(count), go = new CountDownLatch(1);
        UUID owner = userId;
        List<Future<Object>> futures = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            final int index = i;
            futures.add(pool.submit((Callable<Object>) () -> {
                SecurityContextHolder.getContext()
                        .setAuthentication(new UsernamePasswordAuthenticationToken(
                                new AuthenticatedUser(owner, "it@example.test", "x", true, List.of()), null,
                                List.of()));
                try {
                    ready.countDown();
                    go.await();
                    return task.apply(index);
                } catch (Exception ex) {
                    return ex;
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
        }
        ready.await();
        go.countDown();
        List<Object> results = new ArrayList<>();
        for (Future<Object> f : futures)
            results.add(f.get());
        pool.shutdown();
        return results;
    }

    @FunctionalInterface
    private interface ThrowingIntFunction {
        Object apply(int index) throws Exception;
    }
}
