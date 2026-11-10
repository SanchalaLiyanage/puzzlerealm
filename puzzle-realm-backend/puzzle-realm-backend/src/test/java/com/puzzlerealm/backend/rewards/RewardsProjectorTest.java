package com.puzzlerealm.backend.rewards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
import com.puzzlerealm.backend.rewards.domain.LedgerEntryType;
import com.puzzlerealm.backend.rewards.entity.RewardLedgerEntry;
import com.puzzlerealm.backend.rewards.repository.RewardLedgerRepository;
import com.puzzlerealm.backend.rewards.service.RewardAchievementService;
import com.puzzlerealm.backend.rewards.service.RewardsProjector;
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
 * The rewards consumer must credit points exactly once per delivered event and ignore everything
 * that carries none.
 */
class RewardsProjectorTest {
  private static final Instant NOW = Instant.parse("2026-06-10T12:00:00Z");
  private static final Instant EARNED = Instant.parse("2026-06-09T08:30:00Z");
  private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
  private final ProcessedDomainEventRepository processed =
      mock(ProcessedDomainEventRepository.class);
  private final RewardLedgerRepository ledger = mock(RewardLedgerRepository.class);
  private final GameSessionRepository sessions = mock(GameSessionRepository.class);
  private final RewardAchievementService achievements = mock(RewardAchievementService.class);
  private final RewardsProjector projector =
      new RewardsProjector(
          processed, ledger, sessions, achievements, json, Clock.fixed(NOW, ZoneOffset.UTC));
  private final UUID playerId = UUID.randomUUID();
  private final List<RewardLedgerEntry> saved = new ArrayList<>();
  private final Set<UUID> seen = new HashSet<>();

  RewardsProjectorTest() {
    when(processed.existsByConsumerAndEventId(any(), any()))
        .thenAnswer(i -> seen.contains(i.<UUID>getArgument(1)));
    when(processed.save(any()))
        .thenAnswer(
            i -> {
              ProcessedDomainEvent row = i.getArgument(0);
              seen.add(row.getEventId());
              return row;
            });
    when(ledger.existsByEventId(any()))
        .thenAnswer(i -> saved.stream().anyMatch(e -> i.getArgument(0).equals(e.getEventId())));
    when(ledger.save(any()))
        .thenAnswer(
            i -> {
              RewardLedgerEntry e = i.getArgument(0);
              saved.add(e);
              return e;
            });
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

  private GameSession session(GameType type) {
    GameSession session =
        new GameSession(playerId, type, Difficulty.EASY, NOW, NOW.plusSeconds(120));
    when(sessions.findById(session.getId())).thenReturn(Optional.of(session));
    return session;
  }

  @Test
  void creditsSolvedRoundPointsWithTheGameAsSourceAndEvaluatesAchievements() throws Exception {
    projector.on(solved(UUID.randomUUID(), session(GameType.WORD_SCRAMBLE), 120));

    assertEquals(1, saved.size());
    RewardLedgerEntry entry = saved.get(0);
    assertEquals(120, entry.getPoints());
    assertEquals(LedgerEntryType.EARN, entry.getType());
    assertEquals("WORD_SCRAMBLE", entry.getSource());
    assertEquals(playerId, entry.getPlayerId());
    verify(achievements).evaluate(playerId);
  }

  @Test
  void creditsOceanQuestPoints() throws Exception {
    ChallengeClosed closed =
        new ChallengeClosed(
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            playerId,
            "CORAL_FRONTIER",
            "SOLVED",
            75,
            2,
            0.5,
            EARNED);
    projector.on(
        new DispatchedDomainEvent(
            UUID.randomUUID(),
            EventTypes.OCEAN_QUEST_CHALLENGE_SOLVED,
            json.writeValueAsString(closed)));

    assertEquals(75, saved.get(0).getPoints());
    assertEquals("OCEAN_QUEST", saved.get(0).getSource());
  }

  @Test
  void aRedeliveredEventNeverCreditsTwice() throws Exception {
    UUID outboxId = UUID.randomUUID();
    GameSession session = session(GameType.CODEBREAK);
    projector.on(solved(outboxId, session, 90));
    projector.on(solved(outboxId, session, 90));

    assertEquals(1, saved.size());
    verify(achievements, times(1)).evaluate(playerId);
  }

  @Test
  void zeroPointRoundsCreditNothingButAreMarkedProcessed() throws Exception {
    UUID outboxId = UUID.randomUUID();
    projector.on(solved(outboxId, session(GameType.CODEBREAK), 0));

    assertTrue(saved.isEmpty());
    verify(achievements, never()).evaluate(any());
    assertTrue(seen.contains(outboxId));
  }

  @Test
  void unrelatedEventTypesAreIgnored() {
    projector.on(new DispatchedDomainEvent(UUID.randomUUID(), EventTypes.ROUND_EXPIRED, "{}"));

    assertTrue(saved.isEmpty());
    assertTrue(seen.isEmpty());
  }
}
