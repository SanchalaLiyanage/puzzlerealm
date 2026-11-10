package com.puzzlerealm.backend.fishrescue.entity;

import static org.junit.jupiter.api.Assertions.*;

import com.puzzlerealm.backend.auth.entity.*;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.fishrescue.domain.*;
import com.puzzlerealm.backend.game.domain.*;
import com.puzzlerealm.backend.game.entity.*;
import java.time.*;
import org.junit.jupiter.api.Test;

class FishRescueChallengeTest {
  @Test
  void persistsChallengeStateInMemory() {
    Instant now = Instant.EPOCH;
    User user = new User("player", "player@example.test", "encoded", now);
    PlayerProfile player = new PlayerProfile(user, now);
    GameSession session =
        new GameSession(
            player.getId(), GameType.CODEBREAK, Difficulty.EASY, now, now.plusSeconds(60));
    GameRound round = new GameRound(session.getId(), 1);
    var challenge =
        new FishRescueChallenge(
            player,
            session,
            round,
            "https://example.test/fish.png",
            2,
            3,
            now,
            now.plusSeconds(30));
    assertEquals(FishRescueChallengeStatus.ACTIVE, challenge.getStatus());
    assertEquals(2, challenge.getExpectedFishCount());
    challenge.complete(now.plusSeconds(1));
    challenge.markRewardApplied(now.plusSeconds(2));
    assertEquals(FishRescueChallengeStatus.COMPLETED, challenge.getStatus());
    assertNotNull(challenge.getCompletedAt());
    assertNotNull(challenge.getRewardAppliedAt());
    assertThrows(InvalidGameStateException.class, () -> challenge.fail(now.plusSeconds(3)));
  }

  @Test
  void rejectsInvalidCountsAndExpiry() {
    Instant now = Instant.EPOCH;
    User user = new User("player", "player@example.test", "encoded", now);
    PlayerProfile player = new PlayerProfile(user, now);
    GameSession session =
        new GameSession(
            player.getId(), GameType.CODEBREAK, Difficulty.EASY, now, now.plusSeconds(60));
    GameRound round = new GameRound(session.getId(), 1);
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new FishRescueChallenge(
                player,
                session,
                round,
                "https://example.test/fish.png",
                -1,
                1,
                now,
                now.plusSeconds(1)));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new FishRescueChallenge(
                player, session, round, "https://example.test/fish.png", 1, 1, now, now));
  }
}
