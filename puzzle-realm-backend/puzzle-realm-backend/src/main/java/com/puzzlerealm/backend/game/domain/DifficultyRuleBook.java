package com.puzzlerealm.backend.game.domain;

import java.time.Duration;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class DifficultyRuleBook {
  private final Map<Difficulty, DifficultyRules> rules =
      Map.of(
          Difficulty.EASY,
          new DifficultyRules(Duration.ofMinutes(3), 8, 3, 5, 100),
          Difficulty.MEDIUM,
          new DifficultyRules(Duration.ofMinutes(2), 7, 3, 7, 150),
          Difficulty.HARD,
          new DifficultyRules(Duration.ofMinutes(1), 6, 2, 10, 200));

  public DifficultyRules forDifficulty(Difficulty d) {
    return rules.get(d);
  }
}
