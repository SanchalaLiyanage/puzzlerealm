package com.puzzlerealm.backend.wordscramble.api;

import com.puzzlerealm.backend.wordscramble.dto.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@Tag(
    name = "Word Scramble",
    description =
        "Authenticated word puzzle retrieval and idempotent answer submission. Correct answers are"
            + " never returned before submission.")
@SecurityRequirement(name = "sessionCookie")
@RequestMapping("/api/v1/word-scramble/sessions")
public interface WordScrambleApi {
  @GetMapping("/{sessionId}/round")
  WordScrambleRoundResponse round(@PathVariable UUID sessionId);

  @PostMapping("/{sessionId}/answers")
  WordScrambleSubmissionResult answer(
      @PathVariable UUID sessionId, @Valid @RequestBody WordScrambleSubmission request);

  @GetMapping("/{sessionId}/attempts")
  List<WordScrambleAttemptResponse> attempts(@PathVariable UUID sessionId);
}
