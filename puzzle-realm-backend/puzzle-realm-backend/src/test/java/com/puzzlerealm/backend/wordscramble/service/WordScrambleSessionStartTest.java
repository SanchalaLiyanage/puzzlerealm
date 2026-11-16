package com.puzzlerealm.backend.wordscramble.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.service.CurrentPlayer;
import com.puzzlerealm.backend.event.model.GameStartedEvent;
import com.puzzlerealm.backend.event.model.RoundActivatedEvent;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.DifficultyRuleBook;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.dto.StartGameRequest;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameRoundRepository;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.game.service.GameRoundLifecycleService;
import com.puzzlerealm.backend.game.service.GameSessionServiceImpl;
import com.puzzlerealm.backend.game.service.RecoveryStatusSource;
import com.puzzlerealm.backend.game.service.RoundFailureService;
import com.puzzlerealm.backend.wordscramble.config.WordScrambleProperties;
import com.puzzlerealm.backend.wordscramble.domain.WordDictionary;
import com.puzzlerealm.backend.wordscramble.domain.WordScramblePuzzleGenerator;
import com.puzzlerealm.backend.wordscramble.domain.WordScrambleRoundPuzzle;
import com.puzzlerealm.backend.wordscramble.repository.WordScramblePuzzleRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** Create session -> prepare round -> initialise puzzle -> activate round, through the generic engine and the Word Scramble plug-in. */
class WordScrambleSessionStartTest {
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final GameSessionRepository sessions = mock(GameSessionRepository.class);
    private final GameRoundRepository roundRepository = mock(GameRoundRepository.class);
    private final WordScramblePuzzleRepository puzzles = mock(WordScramblePuzzleRepository.class);
    private final CurrentPlayer player = mock(CurrentPlayer.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final UUID playerId = UUID.randomUUID();
    private final WordScrambleProperties rules = new WordScrambleProperties(null, null, null);

    private GameSessionServiceImpl engine() {
        when(player.id()).thenReturn(playerId);
        when(sessions.save(any())).thenAnswer(i -> i.getArgument(0));
        when(roundRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        GameRoundLifecycleService lifecycle = new GameRoundLifecycleService(roundRepository, sessions, clock);
        when(roundRepository.findById(any())).thenAnswer(i -> Optional.of(createdRound[0]));
        var initializer = new WordScramblePuzzleInitializer(puzzles,
                new WordScramblePuzzleGenerator(new WordDictionary(), rules, new Random(5)), rules, clock);
        return new GameSessionServiceImpl(sessions, player, events, clock,
                new RoundCapturingLifecycle(lifecycle), mock(RoundFailureService.class),
                new DifficultyRuleBook(), List.of(initializer),
                mock(RecoveryStatusSource.class), 1);
    }

    private final GameRound[] createdRound = new GameRound[1];

    /** Remembers the round the engine creates so the repository fake can hand it back to activate(). */
    private final class RoundCapturingLifecycle extends GameRoundLifecycleService {
        private final GameRoundLifecycleService delegate;

        RoundCapturingLifecycle(GameRoundLifecycleService delegate) {
            super(roundRepository, sessions, clock);
            this.delegate = delegate;
        }

        @Override
        public GameRound createPreparing(GameSession s, Duration d) {
            createdRound[0] = delegate.createPreparing(s, d);
            return createdRound[0];
        }
    }

    @Test
    void eachDifficultyUsesItsOwnWordScrambleRoundLengthNotTheCodebreakDefault() {
        for (var expected : new Object[][] { { Difficulty.EASY, 120L }, { Difficulty.MEDIUM, 90L },
                { Difficulty.HARD, 60L } }) {
            var difficulty = (Difficulty) expected[0];
            var response = engine().start(new StartGameRequest(GameType.WORD_SCRAMBLE, difficulty));
            assertEquals(NOW.plusSeconds((Long) expected[1]), createdRound[0].getDeadlineAt(),
                    difficulty.name());
            assertEquals(GameRoundStatus.ACTIVE, createdRound[0].getStatus());
            assertEquals(GameType.WORD_SCRAMBLE, response.gameType());
        }
    }

    @Test
    void startPersistsOneScrambledPuzzleAndPublishesStartedAndActivatedEvents() {
        engine().start(new StartGameRequest(GameType.WORD_SCRAMBLE, Difficulty.HARD));

        ArgumentCaptor<java.util.UUID> roundId = ArgumentCaptor.forClass(java.util.UUID.class);
        ArgumentCaptor<WordScrambleRoundPuzzle> puzzle = ArgumentCaptor.forClass(WordScrambleRoundPuzzle.class);
        verify(puzzles).save(roundId.capture(), puzzle.capture());
        assertEquals(createdRound[0].getId(), roundId.getValue());
        assertNotEquals(puzzle.getValue().getAnswer(), puzzle.getValue().getScrambledLetters());
        assertTrue(
                puzzle.getValue().getAnswer().length() >= 7 && puzzle.getValue().getAnswer().length() <= 9);

        ArgumentCaptor<Object> published = ArgumentCaptor.forClass(Object.class);
        verify(events, org.mockito.Mockito.times(2)).publishEvent(published.capture());
        assertTrue(published.getAllValues().get(0) instanceof GameStartedEvent);
        RoundActivatedEvent activated = (RoundActivatedEvent) published.getAllValues().get(1);
        assertEquals("WORD_SCRAMBLE", activated.gameType());
        assertEquals("HARD", activated.difficulty());
        assertEquals(NOW.plusSeconds(60), activated.deadlineAt());
        assertEquals(playerId, activated.playerId());
    }
}
