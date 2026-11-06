package com.puzzlerealm.backend.oceanquest.repository;

import com.puzzlerealm.backend.oceanquest.domain.ChallengeStatus;
import com.puzzlerealm.backend.oceanquest.entity.OceanQuestChallenge;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OceanQuestChallengeRepository extends JpaRepository<OceanQuestChallenge, UUID> {
    List<OceanQuestChallenge> findByRunIdOrderByPositionAsc(UUID runId);

    Optional<OceanQuestChallenge> findByIdAndRunId(UUID id, UUID runId);

    Optional<OceanQuestChallenge> findByRunIdAndStatus(UUID runId, ChallengeStatus status);

    @Query("select c from OceanQuestChallenge c where c.status = com.puzzlerealm.backend.oceanquest.domain.ChallengeStatus.ACTIVE and c.deadlineAt <= :now order by c.deadlineAt")
    List<OceanQuestChallenge> findOverdue(@Param("now") Instant now, Pageable page);

    @Query("select count(c) from OceanQuestChallenge c, OceanQuestRun r where c.runId = r.id and r.playerId = :player and c.status <> com.puzzlerealm.backend.oceanquest.domain.ChallengeStatus.ACTIVE")
    long countClosedForPlayer(@Param("player") UUID player);

    @Query("select count(c) from OceanQuestChallenge c, OceanQuestRun r where c.runId = r.id and r.playerId = :player and c.status = com.puzzlerealm.backend.oceanquest.domain.ChallengeStatus.SOLVED")
    long countSolvedForPlayer(@Param("player") UUID player);
}
