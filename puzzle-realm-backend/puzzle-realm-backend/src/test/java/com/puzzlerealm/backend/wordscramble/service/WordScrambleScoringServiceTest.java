package com.puzzlerealm.backend.wordscramble.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.puzzlerealm.backend.game.domain.Difficulty;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class WordScrambleScoringServiceTest {
    private final WordScrambleScoringService scoring = new WordScrambleScoringService();
    private static final Instant DEADLINE = Instant.parse("2026-01-01T00:02:00Z");

    @Test
    void awardsBasePlusUnusedAttemptsPlusSecondsRemaining() {
        var score = scoring.score(Difficulty.MEDIUM, 2, 4, DEADLINE, DEADLINE.minusSeconds(45));
        assertEquals(200, score.baseScore());
        assertEquals(20, score.attemptBonus());
        assertEquals(45, score.timeBonus());
        assertEquals(265, score.total());
    }

    @Test
    void neverAwardsNegativeBonuses() {
        var score = scoring.score(Difficulty.EASY, 9, 5, DEADLINE, DEADLINE.plusSeconds(10));
        assertEquals(0, score.attemptBonus());
        assertEquals(0, score.timeBonus());
        assertEquals(100, score.total());
    }

    @Test
    void harderDifficultiesAreWorthMore() {
        assertEquals(100, scoring.score(Difficulty.EASY, 1, 1, DEADLINE, DEADLINE).baseScore());
        assertEquals(300, scoring.score(Difficulty.HARD, 1, 1, DEADLINE, DEADLINE).baseScore());
    }
}
