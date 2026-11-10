package com.puzzlerealm.backend.statistics.dto;

import com.puzzlerealm.backend.game.domain.GameType;
import java.util.List;

/**
 * Aggregated player statistics. Win rate is a percentage 0-100, or null when no game has finished
 * yet.
 */
public record PlayerStatisticsResponse(
    int gamesPlayed,
    int gamesWon,
    int gamesLost,
    Integer winRate,
    long totalScore,
    int bestScore,
    List<GameStatisticsResponse> byGame) {
  public record GameStatisticsResponse(
      GameType gameType,
      int gamesPlayed,
      int gamesWon,
      int gamesLost,
      Integer winRate,
      long totalScore,
      int bestScore) {}
}
