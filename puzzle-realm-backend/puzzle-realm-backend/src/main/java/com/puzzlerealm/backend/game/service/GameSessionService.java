package com.puzzlerealm.backend.game.service;

import com.puzzlerealm.backend.game.dto.GameRoundResponse;
import com.puzzlerealm.backend.game.dto.GameSessionResponse;
import com.puzzlerealm.backend.game.dto.StartGameRequest;
import com.puzzlerealm.backend.game.dto.TimeoutResponse;
import java.util.UUID;

/** Application service for player-owned game sessions. Every operation is scoped to the authenticated player. */
public interface GameSessionService {
    GameSessionResponse start(StartGameRequest request);

    GameSessionResponse get(UUID sessionId);

    GameSessionResponse active();

    GameRoundResponse currentRound(UUID sessionId);

    /** Applies the atomic timeout / life-loss / recovery flow and reports the resulting state. */
    TimeoutResponse timeout(UUID sessionId);

    void abandon(UUID sessionId);
}
