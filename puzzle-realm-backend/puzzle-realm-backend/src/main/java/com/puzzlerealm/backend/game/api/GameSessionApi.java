package com.puzzlerealm.backend.game.api;

import com.puzzlerealm.backend.game.dto.*;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RequestMapping("/api/v1/game-sessions")
@Tag(name = "Game sessions", description = "Authenticated player-owned game sessions and round lifecycle operations.")
@SecurityRequirement(name = "sessionCookie")
public interface GameSessionApi {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    GameSessionResponse start(@Valid @RequestBody StartGameRequest request);

    @GetMapping("/active")
    GameSessionResponse active();

    @GetMapping("/{sessionId}")
    GameSessionResponse get(@PathVariable UUID sessionId);

    @GetMapping("/{sessionId}/round")
    GameRoundResponse currentRound(@PathVariable UUID sessionId);

    @PostMapping("/{sessionId}/round/timeout")
    TimeoutResponse timeout(@PathVariable UUID sessionId);

    @PostMapping("/{sessionId}/abandon")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void abandon(@PathVariable UUID sessionId);
}
