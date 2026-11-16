package com.puzzlerealm.backend.codebreak.service;

import com.puzzlerealm.backend.codebreak.domain.SecretCodeGenerator;
import com.puzzlerealm.backend.codebreak.domain.CodebreakPuzzle;
import com.puzzlerealm.backend.codebreak.repository.CodebreakPuzzleRepository;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.service.GamePuzzleInitializer;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
public class CodebreakPuzzleInitializer implements GamePuzzleInitializer {
    private final CodebreakPuzzleRepository repository;
    private final SecretCodeGenerator generator;
    private final Clock clock;

    public CodebreakPuzzleInitializer(CodebreakPuzzleRepository repository, SecretCodeGenerator generator,
            Clock clock) {
        this.repository = repository;
        this.generator = generator;
        this.clock = clock;
    }

    @Override
    public GameType supportedGameType() {
        return GameType.CODEBREAK;
    }

    @Override
    public void initializePuzzle(GameRound round, Difficulty difficulty) {
        if (repository.existsByGameRoundId(round.getId()))
            throw new IllegalStateException("Puzzle already initialized");
        int length = difficulty == Difficulty.EASY ? 3 : difficulty == Difficulty.MEDIUM ? 4 : 5;
        repository.save(round.getId(), new CodebreakPuzzle(generator.generate(length), clock.instant()));
    }
}
