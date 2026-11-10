package com.puzzlerealm.backend.wordscramble.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.game.domain.*;
import com.puzzlerealm.backend.wordscramble.dto.*;
import com.puzzlerealm.backend.wordscramble.service.WordScrambleSubmissionService;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WordScrambleController.class)
class WordScrambleControllerTest {
  @Autowired MockMvc mvc;
  @MockBean WordScrambleSubmissionService service;
  private final UUID session = UUID.randomUUID(), request = UUID.randomUUID();

  @Test
  void authenticatedPlayerGetsSafeRoundOnly() throws Exception {
    when(service.currentRound(session))
        .thenReturn(
            new WordScrambleRoundResponse(
                UUID.randomUUID(),
                "ceano",
                5,
                Difficulty.EASY,
                5,
                0,
                5,
                Instant.parse("2026-01-01T00:01:00Z"),
                Instant.parse("2026-01-01T00:00:00Z"),
                GameRoundStatus.ACTIVE,
                null,
                null));
    mvc.perform(get("/api/v1/word-scramble/sessions/{id}/round", session).with(user("player")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.scrambledLetters").value("ceano"))
        .andExpect(jsonPath("$.answer").doesNotExist())
        .andExpect(jsonPath("$.revealedAnswer").doesNotExist())
        .andExpect(jsonPath("$.wordLength").value(5));
  }

  @Test
  void unauthenticatedPlayerIsRejected() throws Exception {
    mvc.perform(get("/api/v1/word-scramble/sessions/{id}/round", session))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void validAnswerDelegatesToService() throws Exception {
    when(service.submit(eq(session), any()))
        .thenReturn(
            new WordScrambleSubmissionResult(
                request, "ocean", true, 1, 4, GameRoundStatus.SOLVED, Instant.now(), null));
    mvc.perform(
            post("/api/v1/word-scramble/sessions/{id}/answers", session)
                .with(user("player"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestId\":\"" + request + "\",\"answer\":\"OCEAN\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.correct").value(true));
    verify(service).submit(eq(session), any());
  }

  @Test
  void missingCsrfIsRejected() throws Exception {
    mvc.perform(
            post("/api/v1/word-scramble/sessions/{id}/answers", session)
                .with(user("player"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestId\":\"" + request + "\",\"answer\":\"OCEAN\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void invalidAnswerIsRejectedBeforeService() throws Exception {
    mvc.perform(
            post("/api/v1/word-scramble/sessions/{id}/answers", session)
                .with(user("player"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestId\":\"" + request + "\",\"answer\":\" \"}"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void crossPlayerAccessUsesNotFoundPolicy() throws Exception {
    when(service.currentRound(session))
        .thenThrow(new ResourceNotFoundException("Game session was not found"));
    mvc.perform(get("/api/v1/word-scramble/sessions/{id}/round", session).with(user("other")))
        .andExpect(status().isNotFound());
  }

  @Test
  void duplicateRequestReturnsServiceStoredResult() throws Exception {
    var result =
        new WordScrambleSubmissionResult(
            request, "ocean", false, 1, 4, GameRoundStatus.ACTIVE, Instant.now(), null);
    when(service.submit(eq(session), any())).thenReturn(result);
    String json = "{\"requestId\":\"" + request + "\",\"answer\":\"ocean\"}";
    mvc.perform(
            post("/api/v1/word-scramble/sessions/{id}/answers", session)
                .with(user("player"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.attemptNumber").value(1));
    mvc.perform(
            post("/api/v1/word-scramble/sessions/{id}/answers", session)
                .with(user("player"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.attemptNumber").value(1));
  }

  @Test
  void authenticatedPlayerCanReadAttempts() throws Exception {
    when(service.history(session))
        .thenReturn(
            List.of(
                new WordScrambleAttemptResponse(
                    UUID.randomUUID(),
                    request,
                    1,
                    "ocean",
                    false,
                    4,
                    GameRoundStatus.ACTIVE,
                    null,
                    Instant.now())));
    mvc.perform(get("/api/v1/word-scramble/sessions/{id}/attempts", session).with(user("player")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].submittedAnswer").value("ocean"));
  }
}
