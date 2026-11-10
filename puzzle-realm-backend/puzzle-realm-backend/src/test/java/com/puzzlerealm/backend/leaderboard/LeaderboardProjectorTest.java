package com.puzzlerealm.backend.leaderboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.puzzlerealm.backend.event.model.OceanQuestEvents.ChallengeClosed;
import com.puzzlerealm.backend.event.model.RoundSolvedEvent;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher.DispatchedDomainEvent;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.leaderboard.domain.LeaderboardGame;
import com.puzzlerealm.backend.leaderboard.entity.ScoreAward;
import com.puzzlerealm.backend.leaderboard.repository.ScoreAwardRepository;
import com.puzzlerealm.backend.leaderboard.service.LeaderboardProjector;
import com.puzzlerealm.backend.statistics.entity.ProcessedDomainEvent;
import com.puzzlerealm.backend.statistics.repository.ProcessedDomainEventRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * The leaderboard consumer must award exactly once per delivered event and only for events that
 * carry points.
 */
class LeaderboardProjectorTest {
  private static final Instant NOW = Instant.parse("2026-06-10T12:00:00Z");
  private static final Instant EARNED = Instant.parse("2026-06-09T08:30:00Z");
  private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
  private final ProcessedDomainEventRepository processed =
      mock(ProcessedDomainEventRepository.class);
  private final ScoreAwardRepository awards = mock(ScoreAwardRepository.class);
  private final GameSessionRepository sessions = mock(GameSessionRepository.class);
  private final LeaderboardProjector projector =
      new LeaderboardProjector(processed, awards, sessions, json, Clock.fixed(NOW, ZoneOffset.UTC));
  private final UUID playerId = UUID.randomUUID();
  private final List<ScoreAward> saved = new ArrayList<>();
  private final Set<UUID> ledger = new HashSet<>();

  LeaderboardProjectorTest() {
    when(processed.existsByConsumerAndEventId(any(), any()))
        .thenAnswer(i -> ledger.contains(i.<UUID>getArgument(1)));
    when(processed.save(any()))
        .thenAnswer(
            i -> {
              ProcessedDomainEvent row = i.getArgument(0);
              ledger.add(row.getEventId());
              return row;
            });
    when(awards.existsByEventId(any()))
        .thenAnswer(i -> saved.stream().anyMatch(a -> a.getEventId().equals(i.getArgument(0))));
    when(awards.save(any()))
        .thenAnswer(
            i -> {
              ScoreAward a = i.getArgument(0);
              saved.add(a);
              return a;
            });
  }

  private GameSession session(GameType type) {
    GameSession session =
        new GameSession(playerId, type, Difficulty.EASY, NOW, NOW.plusSeconds(120));
    when(sessions.findById(session.getId())).thenReturn(Optional.of(session));
    return session;
  }

  private DispatchedDomainEvent solved(UUID outboxId, GameSession session, int score)
      throws Exception {
    return new DispatchedDomainEvent(
        outboxId,
        EventTypes.ROUND_SOLVED,
        json.writeValueAsString(
            new RoundSolvedEvent(
                UUID.randomUUID(), session.getId(), UUID.randomUUID(), playerId, score, EARNED)));
  }

  private DispatchedDomainEvent ocean(UUID outboxId, int points) throws Exception {
    return new DispatchedDomainEvent(
        outboxId,
        EventTypes.OCEAN_QUEST_CHALLENGE_SOLVED,
        json.writeValueAsString(
            new ChallengeClosed(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                playerId,
                "CORAL_FRONTIER",
                "SOLVED",
                points,
                1,
                0.5,
                EARNED)));
  }

  @Test
  void solvedRoundAwardsItsScoreToTheSessionsGameAtTheTimeItWasEarned() throws Exception {
    projector.on(solved(UUID.randomUUID(), session(GameType.CODEBREAK), 240));
    assertEquals(1, saved.size());
    ScoreAward award = saved.get(0);
    assertEquals(LeaderboardGame.CODEBREAK, award.getGame());
    assertEquals(240, award.getPoints());
    assertEquals(playerId, award.getPlayerId());
    assertEquals(
        EARNED,
        award.getAwardedAt(),
        "awarded_at must be the score timestamp, not the consumer's processing time");
  }

  @Test
  void oceanQuestSolvedChallengeAwardsItsPoints() throws Exception {
    projector.on(ocean(UUID.randomUUID(), 130));
    assertEquals(LeaderboardGame.OCEAN_QUEST, saved.get(0).getGame());
    assertEquals(130, saved.get(0).getPoints());
  }

  @Test
  void redeliveringTheSameEventNeverAwardsTwice() throws Exception {
    var delivery = solved(UUID.randomUUID(), session(GameType.WORD_SCRAMBLE), 300);
    projector.on(delivery);
    projector.on(delivery);
    projector.on(delivery);
    assertEquals(1, saved.size());
    verify(processed, org.mockito.Mockito.times(1)).save(any(ProcessedDomainEvent.class));
  }

  @Test
  void duplicateAwardIsDetectedEvenIfTheLedgerRowIsMissing() throws Exception {
    UUID outboxId = UUID.randomUUID();
    var delivery = ocean(outboxId, 50);
    projector.on(delivery);
    ledger.clear();
    projector.on(delivery);
    assertEquals(1, saved.size());
  }

  @Test
  void distinctEventsAccumulate() throws Exception {
    GameSession s = session(GameType.CODEBREAK);
    projector.on(solved(UUID.randomUUID(), s, 100));
    projector.on(solved(UUID.randomUUID(), s, 150));
    assertEquals(250, saved.stream().mapToInt(ScoreAward::getPoints).sum());
  }

  @Test
  void zeroPointAndFishRescueEventsAreAcknowledgedWithoutAnAward() throws Exception {
    projector.on(solved(UUID.randomUUID(), session(GameType.CODEBREAK), 0));
    projector.on(solved(UUID.randomUUID(), session(GameType.FISH_RESCUE), 400));
    assertTrue(saved.isEmpty());
    verify(processed, org.mockito.Mockito.times(2)).save(any(ProcessedDomainEvent.class));
  }

  @Test
  void recoveryAndOtherEventTypesAreIgnored() {
    projector.on(new DispatchedDomainEvent(UUID.randomUUID(), EventTypes.RECOVERY_GRANTED, "{}"));
    projector.on(new DispatchedDomainEvent(UUID.randomUUID(), EventTypes.ROUND_FAILED, "{}"));
    projector.on(
        new DispatchedDomainEvent(
            UUID.randomUUID(), EventTypes.OCEAN_QUEST_CHALLENGE_FAILED, "{}"));
    verify(processed, never()).save(any());
    verify(awards, never()).save(any());
  }

  @Test
  void malformedPayloadFailsSoTheOutboxRetries() {
    assertThrows(
        IllegalStateException.class,
        () ->
            projector.on(
                new DispatchedDomainEvent(UUID.randomUUID(), EventTypes.ROUND_SOLVED, "not json")));
    verify(processed, never()).save(any());
  }
}
