package com.puzzlerealm.backend.game.service;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import java.time.Duration;
import java.util.Optional;

/**
 * Extension point implemented once per game module. The generic game engine knows nothing about
 * individual games: it asks the module registered for the requested {@link GameType} to build its puzzle
 * and, optionally, to state how long a round lasts.
 */
public interface GamePuzzleInitializer {
    GameType supportedGameType();

    void initializePuzzle(GameRound round, Difficulty difficulty);

    /** Game-specific round length; empty means "use the shared DifficultyRuleBook default". */
    default Optional<Duration> roundDuration(Difficulty difficulty) {
        return Optional.empty();
    }
}
