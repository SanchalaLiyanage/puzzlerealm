package com.puzzlerealm.backend.oceanquest.service;

import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.oceanquest.config.OceanQuestProperties;
import com.puzzlerealm.backend.oceanquest.domain.OceanQuestAchievement;
import com.puzzlerealm.backend.oceanquest.domain.RunStatus;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.AchievementView;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.HistoryEntry;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.LeaderboardEntry;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.MissionSummary;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.StatsResponse;
import com.puzzlerealm.backend.oceanquest.entity.OceanQuestAchievementUnlock;
import com.puzzlerealm.backend.oceanquest.entity.OceanQuestRun;
import com.puzzlerealm.backend.oceanquest.repository.OceanQuestAchievementRepository;
import com.puzzlerealm.backend.oceanquest.repository.OceanQuestChallengeRepository;
import com.puzzlerealm.backend.oceanquest.repository.OceanQuestRunRepository;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read side: missions, progress, history, statistics, achievements and leaderboards. */
@Service
@Transactional(readOnly = true)
public class OceanQuestQueryService {
  private static final List<RunStatus> FINISHED = List.of(RunStatus.PASSED, RunStatus.FAILED);

  private final OceanQuestRunRepository runs;
  private final OceanQuestChallengeRepository challenges;
  private final OceanQuestAchievementRepository achievements;
  private final PlayerProfileRepository profiles;
  private final CurrentUserProvider current;
  private final OceanQuestProperties properties;

  public OceanQuestQueryService(
      OceanQuestRunRepository runs,
      OceanQuestChallengeRepository challenges,
      OceanQuestAchievementRepository achievements,
      PlayerProfileRepository profiles,
      CurrentUserProvider current,
      OceanQuestProperties properties) {
    this.runs = runs;
    this.challenges = challenges;
    this.achievements = achievements;
    this.profiles = profiles;
    this.current = current;
    this.properties = properties;
  }

  public List<MissionSummary> missions() {
    UUID player = playerId();
    List<OceanQuestRun> mine = runs.findByPlayerId(player);
    var names =
        properties.missions().stream().collect(Collectors.toMap(m -> m.code(), m -> m.name()));
    return properties.missions().stream()
        .map(
            m -> {
              var forMission =
                  mine.stream().filter(r -> r.getMissionCode().equals(m.code())).toList();
              boolean unlocked =
                  m.unlockAfter() == null
                      || mine.stream()
                          .anyMatch(
                              r ->
                                  r.getMissionCode().equals(m.unlockAfter())
                                      && r.getStatus() == RunStatus.PASSED);
              int best =
                  forMission.stream()
                      .filter(r -> FINISHED.contains(r.getStatus()))
                      .mapToInt(OceanQuestRun::getScore)
                      .max()
                      .orElse(0);
              int passed =
                  (int) forMission.stream().filter(r -> r.getStatus() == RunStatus.PASSED).count();
              UUID active =
                  forMission.stream()
                      .filter(OceanQuestRun::isActive)
                      .map(OceanQuestRun::getId)
                      .findFirst()
                      .orElse(null);
              String requirement =
                  m.unlockAfter() == null
                      ? null
                      : "Pass " + names.get(m.unlockAfter()) + " to unlock";
              return new MissionSummary(
                  m.code(),
                  m.name(),
                  m.tagline(),
                  m.difficulty(),
                  m.challengeCount(),
                  m.secondsPerChallenge(),
                  m.maxAttempts(),
                  m.basePoints(),
                  unlocked,
                  requirement,
                  best,
                  passed,
                  active);
            })
        .toList();
  }

  public List<HistoryEntry> history(int limit) {
    int size = Math.max(1, Math.min(limit, 50));
    return runs
        .findByPlayerIdAndStatusInOrderByCompletedAtDesc(
            playerId(), FINISHED, PageRequest.of(0, size))
        .stream()
        .map(
            r ->
                new HistoryEntry(
                    r.getId(),
                    r.getMissionCode(),
                    properties.mission(r.getMissionCode()).name(),
                    r.getStatus(),
                    r.getScore(),
                    r.getCorrectCount(),
                    r.getTotalChallenges(),
                    r.getBestStreak(),
                    r.getCompletedAt()))
        .toList();
  }

  public StatsResponse stats() {
    UUID player = playerId();
    List<OceanQuestRun> mine = runs.findByPlayerId(player);
    var finished = mine.stream().filter(r -> FINISHED.contains(r.getStatus())).toList();
    long attempted = challenges.countClosedForPlayer(player);
    long solved = challenges.countSolvedForPlayer(player);
    Map<String, OceanQuestAchievementUnlock> unlocked =
        achievements.findByPlayerId(player).stream()
            .collect(Collectors.toMap(OceanQuestAchievementUnlock::getCode, Function.identity()));
    List<AchievementView> views = new ArrayList<>();
    for (OceanQuestAchievement a : OceanQuestAchievement.values()) {
      var u = unlocked.get(a.name());
      views.add(
          new AchievementView(
              a.name(),
              a.title(),
              a.description(),
              u != null,
              u == null ? null : u.getUnlockedAt()));
    }
    views.sort(Comparator.comparing(AchievementView::unlocked).reversed());
    return new StatsResponse(
        finished.size(),
        (int) finished.stream().filter(r -> r.getStatus() == RunStatus.PASSED).count(),
        attempted,
        solved,
        attempted == 0 ? 0 : (double) solved / attempted,
        finished.stream().mapToLong(OceanQuestRun::getScore).sum(),
        mine.stream().mapToInt(OceanQuestRun::getBestStreak).max().orElse(0),
        views);
  }

  public List<LeaderboardEntry> leaderboard(String missionCode) {
    String code = properties.mission(missionCode).code();
    var rows = runs.leaderboard(code, FINISHED, PageRequest.of(0, 10));
    List<LeaderboardEntry> entries = new ArrayList<>();
    for (int i = 0; i < rows.size(); i++)
      entries.add(new LeaderboardEntry(i + 1, rows.get(i).displayName(), rows.get(i).bestScore()));
    return entries;
  }

  private UUID playerId() {
    return profiles
        .findByUserId(current.userId())
        .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"))
        .getId();
  }
}
