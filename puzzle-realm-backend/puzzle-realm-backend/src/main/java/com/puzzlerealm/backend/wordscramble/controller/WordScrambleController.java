package com.puzzlerealm.backend.wordscramble.controller;

import com.puzzlerealm.backend.wordscramble.api.WordScrambleApi;
import com.puzzlerealm.backend.wordscramble.dto.*;
import com.puzzlerealm.backend.wordscramble.service.WordScrambleSubmissionService;
import java.util.*;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WordScrambleController implements WordScrambleApi {
    private final WordScrambleSubmissionService service;

    public WordScrambleController(WordScrambleSubmissionService service) {
        this.service = service;
    }

    public WordScrambleRoundResponse round(UUID sessionId) {
        return service.currentRound(sessionId);
    }

    public WordScrambleSubmissionResult answer(UUID sessionId, WordScrambleSubmission request) {
        return service.submit(sessionId, request);
    }

    public List<WordScrambleAttemptResponse> attempts(UUID sessionId) {
        return service.history(sessionId);
    }
}
