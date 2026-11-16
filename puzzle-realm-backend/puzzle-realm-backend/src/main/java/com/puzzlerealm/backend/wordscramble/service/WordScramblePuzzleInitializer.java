package com.puzzlerealm.backend.wordscramble.service;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.service.GamePuzzleInitializer;
import com.puzzlerealm.backend.wordscramble.config.WordScrambleProperties;
import com.puzzlerealm.backend.wordscramble.domain.WordScramblePuzzleGenerator;
import com.puzzlerealm.backend.wordscramble.domain.WordScrambleRoundPuzzle;
import com.puzzlerealm.backend.wordscramble.repository.WordScramblePuzzleRepository;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Plugs Word Scramble into the generic game engine: builds the persisted puzzle and states the round length. */
@Component
public class WordScramblePuzzleInitializer implements GamePuzzleInitializer {
    private final WordScramblePuzzleRepository repository;
    private final WordScramblePuzzleGenerator generator;
    private final WordScrambleProperties rules;
    private final Clock clock;

    public WordScramblePuzzleInitializer(WordScramblePuzzleRepository repository,
            WordScramblePuzzleGenerator generator, WordScrambleProperties rules, Clock clock) {
        this.repository = repository;
        this.generator = generator;
        this.rules = rules;
        this.clock = clock;
    }

    @Override
    public GameType supportedGameType() {
        return GameType.WORD_SCRAMBLE;
    }

    @Override
    public Optional<Duration> roundDuration(Difficulty difficulty) {
        return Optional.of(rules.forDifficulty(difficulty).duration());
    }

    @Override
    public void initializePuzzle(GameRound round, Difficulty difficulty) {
        if (repository.existsByGameRoundId(round.getId()))
            throw new IllegalStateException("Puzzle already initialized");
        var puzzle = generator.generate(difficulty);
        repository.save(round.getId(), new WordScrambleRoundPuzzle(puzzle.answer(), puzzle.scrambledLetters(),
                difficulty, clock.instant()));
    }
}
