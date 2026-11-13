package com.puzzlerealm.backend.oceanquest.repository;

import com.puzzlerealm.backend.oceanquest.domain.RunStatus;
import com.puzzlerealm.backend.oceanquest.entity.OceanQuestRun;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OceanQuestRunRepository extends JpaRepository<OceanQuestRun, UUID> {
    /** Aggregated leaderboard row: the best finished run of one player for one mission. */
    record LeaderboardRow(String displayName, Integer bestScore) {
    }

    Optional<OceanQuestRun> findByIdAndPlayerId(UUID id, UUID playerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from OceanQuestRun r where r.id = :id and r.playerId = :player")
    Optional<OceanQuestRun> findByIdAndPlayerIdForUpdate(@Param("id") UUID id, @Param("player") UUID player);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from OceanQuestRun r where r.id = :id")
    Optional<OceanQuestRun> findByIdForUpdate(@Param("id") UUID id);

    Optional<OceanQuestRun> findFirstByPlayerIdAndMissionCodeAndStatus(UUID playerId, String missionCode,
            RunStatus status);

    boolean existsByPlayerIdAndMissionCodeAndStatus(UUID playerId, String missionCode, RunStatus status);

    List<OceanQuestRun> findByPlayerIdAndStatusInOrderByCompletedAtDesc(UUID playerId,
            List<RunStatus> statuses, Pageable page);

    List<OceanQuestRun> findByPlayerId(UUID playerId);

    @Query("select new com.puzzlerealm.backend.oceanquest.repository.OceanQuestRunRepository$LeaderboardRow(p.displayName, max(r.score)) "
            + "from OceanQuestRun r, PlayerProfile p where p.id = r.playerId and r.missionCode = :mission and r.status in :finished "
            + "group by p.id, p.displayName order by max(r.score) desc, p.displayName asc")
    List<LeaderboardRow> leaderboard(@Param("mission") String mission,
            @Param("finished") List<RunStatus> finished, Pageable page);
}
