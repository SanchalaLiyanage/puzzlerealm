package com.puzzlerealm.backend.leaderboard.service;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.leaderboard.domain.LeaderboardGame;
import com.puzzlerealm.backend.leaderboard.domain.LeaderboardRange;
import com.puzzlerealm.backend.leaderboard.dto.LeaderboardResponse;
import com.puzzlerealm.backend.leaderboard.dto.LeaderboardResponse.Entry;
import com.puzzlerealm.backend.leaderboard.repository.LeaderboardQueryRepository;
import com.puzzlerealm.backend.leaderboard.repository.LeaderboardQueryRepository.Row;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeaderboardService {
  public static final int MAX_PAGE_SIZE = 50;

  private final LeaderboardQueryRepository board;
  private final PlayerProfileRepository profiles;
  private final CurrentUserProvider current;
  private final Clock clock;

  public LeaderboardService(
      LeaderboardQueryRepository board,
      PlayerProfileRepository profiles,
      CurrentUserProvider current,
      Clock clock) {
    this.board = board;
    this.profiles = profiles;
    this.current = current;
    this.clock = clock;
  }

  /**
   * {@code game} null means the overall board. The caller is always the authenticated player; no
   * player id is accepted.
   */
  @Transactional(readOnly = true)
  public LeaderboardResponse leaderboard(
      LeaderboardGame game, LeaderboardRange range, int page, int size) {
    if (page < 0 || size < 1 || size > MAX_PAGE_SIZE)
      throw new IllegalArgumentException("Invalid paging");
    PlayerProfile me =
        profiles
            .findByUserId(current.userId())
            .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"));
    Instant since = range.since(clock.instant());
    long total = board.countPlayers(game, since);
    List<Entry> entries =
        board.page(game, since, size, (long) page * size).stream()
            .map(r -> entry(r, me.getId()))
            .toList();
    Entry top =
        page == 0 && !entries.isEmpty()
            ? entries.get(0)
            : board.page(game, since, 1, 0).stream()
                .findFirst()
                .map(r -> entry(r, me.getId()))
                .orElse(null);
    Entry mine =
        board
            .forPlayer(game, since, me.getId())
            .map(r -> entry(r, me.getId()))
            .orElseGet(
                () ->
                    new Entry(
                        null,
                        me.getDisplayName(),
                        me.getAvatarKey(),
                        avatarUrl(me.getUser().getUsername(), me.getAvatarUpdatedAt()),
                        me.getLevel(),
                        0,
                        true));
    return new LeaderboardResponse(
        game == null ? "OVERALL" : game.name(),
        range,
        page,
        size,
        total,
        (int) Math.ceil(total / (double) size),
        entries,
        top,
        mine);
  }

  private static Entry entry(Row row, UUID me) {
    return new Entry(
        row.rank(),
        row.displayName(),
        row.avatarKey(),
        avatarUrl(row.username(), row.avatarUpdatedAt()),
        row.level(),
        row.totalPoints(),
        row.playerId().equals(me));
  }

  /**
   * Same URL shape the profile endpoint returns; the upload time busts the long-lived private
   * cache. Null when no picture was uploaded.
   */
  private static String avatarUrl(String username, Instant updatedAt) {
    return updatedAt == null
        ? null
        : "/api/v1/players/" + username + "/avatar?v=" + updatedAt.toEpochMilli();
  }
}
