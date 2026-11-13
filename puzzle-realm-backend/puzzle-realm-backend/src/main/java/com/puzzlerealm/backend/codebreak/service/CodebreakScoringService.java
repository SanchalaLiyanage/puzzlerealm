package com.puzzlerealm.backend.codebreak.service;

import com.puzzlerealm.backend.codebreak.domain.CodebreakScore;
import com.puzzlerealm.backend.game.domain.Difficulty;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class CodebreakScoringService {
    public CodebreakScore score(Difficulty difficulty, int attemptsUsed, int maxAttempts, Instant deadline,
            Instant now) {
        int base = switch (difficulty) {
        case EASY -> 100;
        case MEDIUM -> 200;
        case HARD -> 300;
        };
        int attemptBonus = Math.max(0, maxAttempts - attemptsUsed) * 10;
        int timeBonus = (int) Math.max(0, Duration.between(now, deadline).toSeconds());
        return new CodebreakScore(base, attemptBonus, timeBonus);
    }
}
