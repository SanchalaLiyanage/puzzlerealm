package com.puzzlerealm.backend.fishrescue.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.Challenge;
import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.Result;
import com.puzzlerealm.backend.fishrescue.service.FishRescueChallengeService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FishRescueController.class)
class FishRescueControllerTest {
    @Autowired
    MockMvc mvc;
    @MockBean
    FishRescueChallengeService service;
    private final UUID challengeId = UUID.randomUUID();
    private final UUID requestId = UUID.randomUUID();

    @Test
    void ownerCanSubmitSafeAnswerAndNoExpectedCountsLeak() throws Exception {
        when(service.answer(eq(challengeId), any())).thenReturn(new Result(true,
                FishRescueChallengeStatus.COMPLETED, true, Instant.EPOCH.plusSeconds(60), 0));
        mvc.perform(post("/api/v1/fish-rescue/challenges/{id}/answers", challengeId).with(user("player"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestId\":\"" + requestId + "\",\"fishCount\":4}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.expectedFishCount").doesNotExist())
                .andExpect(jsonPath("$.expectedChestCount").doesNotExist());
        verify(service).answer(eq(challengeId), any());
    }

    @Test
    void authenticationAndCsrfAreRequiredForAnswers() throws Exception {
        String json = "{\"requestId\":\"" + requestId + "\",\"fishCount\":4}";
        mvc.perform(post("/api/v1/fish-rescue/challenges/{id}/answers", challengeId).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/fish-rescue/challenges/{id}/answers", challengeId).with(user("player"))
                .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isForbidden());
    }

    @Test
    void crossPlayerAndConflictingRequestUseExistingErrorConventions() throws Exception {
        when(service.get(challengeId)).thenThrow(new ResourceNotFoundException("Challenge was not found"));
        mvc.perform(get("/api/v1/fish-rescue/challenges/{id}", challengeId).with(user("other")))
                .andExpect(status().isNotFound());
        doThrow(new InvalidGameStateException("requestId was reused with a different answer")).when(service)
                .answer(eq(challengeId), any());
        mvc.perform(post("/api/v1/fish-rescue/challenges/{id}/answers", challengeId).with(user("player"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestId\":\"" + requestId + "\",\"fishCount\":4}"))
                .andExpect(status().isConflict());
    }

    @Test
    void ownerCanReadSafeChallengeAndResult() throws Exception {
        when(service.get(challengeId)).thenReturn(new Challenge(challengeId, "https://example.test/fish.png",
                FishRescueChallengeStatus.ACTIVE, Instant.EPOCH.plusSeconds(60)));
        when(service.result(challengeId))
                .thenReturn(new Result(false, FishRescueChallengeStatus.ACTIVE, false, null, null));
        mvc.perform(get("/api/v1/fish-rescue/challenges/{id}", challengeId).with(user("player")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value("https://example.test/fish.png"))
                .andExpect(jsonPath("$.expectedFishCount").doesNotExist());
        mvc.perform(get("/api/v1/fish-rescue/challenges/{id}/result", challengeId).with(user("player")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(false));
    }
}
