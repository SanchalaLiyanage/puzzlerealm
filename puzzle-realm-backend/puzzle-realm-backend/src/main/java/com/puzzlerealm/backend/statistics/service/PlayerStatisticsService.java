package com.puzzlerealm.backend.statistics.service;

import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import com.puzzlerealm.backend.statistics.dto.PlayerStatisticsResponse;
import com.puzzlerealm.backend.statistics.dto.PlayerStatisticsResponse.GameStatisticsResponse;
import com.puzzlerealm.backend.statistics.entity.PlayerGameStatistics;
import com.puzzlerealm.backend.statistics.repository.PlayerGameStatisticsRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerStatisticsService {
    private final PlayerGameStatisticsRepository statistics;
    private final PlayerProfileRepository profiles;
    private final CurrentUserProvider current;

    public PlayerStatisticsService(PlayerGameStatisticsRepository statistics,
            PlayerProfileRepository profiles, CurrentUserProvider current) {
        this.statistics = statistics;
        this.profiles = profiles;
        this.current = current;
    }

    /** Owner is always the authenticated player; there is no player id in the request. */
    @Transactional(readOnly = true)
    public PlayerStatisticsResponse mine() {
        var playerId = profiles.findByUserId(current.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found")).getId();
        List<PlayerGameStatistics> rows = statistics.findByPlayerId(playerId).stream()
                .sorted(Comparator.comparing(PlayerGameStatistics::getGameType)).toList();
        int played = rows.stream().mapToInt(PlayerGameStatistics::getGamesPlayed).sum();
        int won = rows.stream().mapToInt(PlayerGameStatistics::getGamesWon).sum();
        int lost = rows.stream().mapToInt(PlayerGameStatistics::getGamesLost).sum();
        long total = rows.stream().mapToLong(PlayerGameStatistics::getTotalScore).sum();
        int best = rows.stream().mapToInt(PlayerGameStatistics::getBestScore).max().orElse(0);
        return new PlayerStatisticsResponse(played, won, lost, rate(won, played), total, best,
                rows.stream()
                        .map(r -> new GameStatisticsResponse(r.getGameType(), r.getGamesPlayed(),
                                r.getGamesWon(), r.getGamesLost(), rate(r.getGamesWon(), r.getGamesPlayed()),
                                r.getTotalScore(), r.getBestScore()))
                        .toList());
    }

    static Integer rate(int won, int played) {
        return played == 0 ? null : Math.round(won * 100f / played);
    }
}
