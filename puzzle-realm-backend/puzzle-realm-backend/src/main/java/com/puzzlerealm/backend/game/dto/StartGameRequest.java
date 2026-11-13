package com.puzzlerealm.backend.game.dto;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import jakarta.validation.constraints.NotNull;

public record StartGameRequest(@NotNull GameType gameType, @NotNull Difficulty difficulty) {
}
