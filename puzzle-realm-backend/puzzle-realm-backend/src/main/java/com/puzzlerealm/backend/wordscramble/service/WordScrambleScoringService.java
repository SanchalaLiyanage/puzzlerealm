package com.puzzlerealm.backend.wordscramble.service;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.wordscramble.domain.WordScrambleScore;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Service;

/**
 * Base by difficulty, +10 per unused attempt, +1 per second left. A pure function of server-side
 * facts.
 */
@Service
public class WordScrambleScoringService {
  public WordScrambleScore score(
      Difficulty difficulty,
      int attemptsUsed,
      int maxAttempts,
      Instant deadline,
      Instant solvedAt) {
    int base =
        switch (difficulty) {
          case EASY -> 100;
          case MEDIUM -> 200;
          case HARD -> 300;
        };
    int attemptBonus = Math.max(0, maxAttempts - attemptsUsed) * 10;
    int timeBonus = (int) Math.max(0, Duration.between(solvedAt, deadline).toSeconds());
    return new WordScrambleScore(base, attemptBonus, timeBonus);
  }
}
