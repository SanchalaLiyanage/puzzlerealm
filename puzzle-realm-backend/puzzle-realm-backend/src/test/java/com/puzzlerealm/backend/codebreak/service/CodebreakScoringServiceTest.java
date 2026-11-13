package com.puzzlerealm.backend.codebreak.service;

import static org.junit.jupiter.api.Assertions.*;
import com.puzzlerealm.backend.game.domain.Difficulty;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CodebreakScoringServiceTest {
    private final CodebreakScoringService scoring = new CodebreakScoringService();
    private final Instant now = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void scoresEasy() {
        var score = scoring.score(Difficulty.EASY, 3, 8, now.plusSeconds(60), now);
        assertEquals(100, score.baseScore());
        assertEquals(50, score.attemptBonus());
        assertEquals(60, score.timeBonus());
        assertEquals(210, score.total());
    }

    @Test
    void scoresMedium() {
        assertEquals(200, scoring.score(Difficulty.MEDIUM, 7, 7, now, now).baseScore());
    }

    @Test
    void scoresHard() {
        assertEquals(300, scoring.score(Difficulty.HARD, 6, 6, now, now).baseScore());
    }

    @Test
    void doesNotAwardPastDeadlineTime() {
        assertEquals(0, scoring.score(Difficulty.EASY, 8, 8, now.minusSeconds(1), now).timeBonus());
    }
}
