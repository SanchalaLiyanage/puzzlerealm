package com.puzzlerealm.backend.game.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.dto.TimeoutResponse;
import com.puzzlerealm.backend.game.service.GameSessionService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

/** The controller is a thin adapter over {@link GameSessionService}; this checks the HTTP security contract. */
@WebMvcTest(GameSessionController.class)
class GameSessionTimeoutSecurityTest {
    @Autowired
    MockMvc mvc;
    @MockBean
    GameSessionService games;
    private final UUID sessionId = UUID.randomUUID();

    @Test
    void unauthenticatedTimeoutIsRejected() throws Exception {
        mvc.perform(post("/api/v1/game-sessions/{id}/round/timeout", sessionId).with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingCsrfIsRejected() throws Exception {
        mvc.perform(post("/api/v1/game-sessions/{id}/round/timeout", sessionId).with(user("player")))
                .andExpect(status().isForbidden());
    }

    @Test
    void authenticatedCsrfRequestDelegatesToTheService() throws Exception {
        when(games.timeout(sessionId))
                .thenReturn(new TimeoutResponse(GameSessionStatus.ACTIVE, GameRoundStatus.ACTIVE, 3,
                        Instant.EPOCH, Instant.EPOCH, false));

        mvc.perform(
                post("/api/v1/game-sessions/{id}/round/timeout", sessionId).with(user("player")).with(csrf()))
                .andExpect(status().isOk());

        verify(games).timeout(sessionId);
    }
}
