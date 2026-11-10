package com.puzzlerealm.backend.game.service;

import com.puzzlerealm.backend.game.domain.*;
import com.puzzlerealm.backend.game.dto.*;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class GameCatalogService {
  private final Map<GameType, GameCatalogEntry> games =
      Map.of(
          GameType.CODEBREAK,
          new GameCatalogEntry(
              GameType.CODEBREAK,
              "Codebreak",
              "Deduce the secret code",
              List.of(Difficulty.values()),
              List.of("attempt-limits", "clues")),
          GameType.WORD_SCRAMBLE,
          new GameCatalogEntry(
              GameType.WORD_SCRAMBLE,
              "Word Scramble",
              "Unscramble a word",
              List.of(Difficulty.values()),
              List.of("hints", "scoring")));

  public List<GameCatalogEntry> all() {
    return games.values().stream().toList();
  }

  public GameCatalogEntry one(GameType type) {
    if (type == GameType.FISH_RESCUE)
      throw new IllegalArgumentException("Fish Rescue is a recovery game");
    return games.get(type);
  }
}
