package com.puzzlerealm.backend.game.service;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import java.time.Duration;
import java.util.Optional;


public interface GamePuzzleInitializer {
    GameType supportedGameType();

    void initializePuzzle(GameRound round, Difficulty difficulty);

    // Game-specific round length; empty means "use the shared DifficultyRuleBook default".
    default Optional<Duration> roundDuration(Difficulty difficulty) {
        return Optional.empty();
    }
}
