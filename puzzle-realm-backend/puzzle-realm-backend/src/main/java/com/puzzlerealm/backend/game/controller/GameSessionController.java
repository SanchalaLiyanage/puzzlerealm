package com.puzzlerealm.backend.game.controller;

import com.puzzlerealm.backend.game.api.GameSessionApi;
import com.puzzlerealm.backend.game.dto.GameRoundResponse;
import com.puzzlerealm.backend.game.dto.GameSessionResponse;
import com.puzzlerealm.backend.game.dto.StartGameRequest;
import com.puzzlerealm.backend.game.dto.TimeoutResponse;
import com.puzzlerealm.backend.game.service.GameSessionService;
import java.util.UUID;
import org.springframework.web.bind.annotation.RestController;

/** Thin HTTP adapter: translates requests to {@link GameSessionService} calls and holds no business logic. */
@RestController
public class GameSessionController implements GameSessionApi {
    private final GameSessionService service;

    public GameSessionController(GameSessionService service) {
        this.service = service;
    }

    @Override
    public GameSessionResponse start(StartGameRequest request) {
        return service.start(request);
    }

    @Override
    public GameSessionResponse active() {
        return service.active();
    }

    @Override
    public GameSessionResponse get(UUID sessionId) {
        return service.get(sessionId);
    }

    @Override
    public GameRoundResponse currentRound(UUID sessionId) {
        return service.currentRound(sessionId);
    }

    @Override
    public TimeoutResponse timeout(UUID sessionId) {
        return service.timeout(sessionId);
    }

    @Override
    public void abandon(UUID sessionId) {
        service.abandon(sessionId);
    }
}
