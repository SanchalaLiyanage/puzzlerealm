package com.puzzlerealm.backend.statistics.repository;

import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.statistics.entity.PlayerGameStatistics;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerGameStatisticsRepository extends JpaRepository<PlayerGameStatistics, UUID> {
    Optional<PlayerGameStatistics> findByPlayerIdAndGameType(UUID playerId, GameType gameType);

    List<PlayerGameStatistics> findByPlayerId(UUID playerId);
}
