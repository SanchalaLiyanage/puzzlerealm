package com.puzzlerealm.backend.fishrescue.repository;

import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.fishrescue.entity.FishRescueChallenge;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FishRescueChallengeRepository extends JpaRepository<FishRescueChallenge, UUID> {
    Optional<FishRescueChallenge> findByIdAndPlayerId(UUID id, UUID playerId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select c from FishRescueChallenge c where c.id=:id and c.player.id=:player")
    Optional<FishRescueChallenge> findByIdAndPlayerIdForUpdate(
            @org.springframework.data.repository.query.Param("id") UUID id,
            @org.springframework.data.repository.query.Param("player") UUID player);

    Optional<FishRescueChallenge> findBySourceRoundId(UUID sourceRoundId);

    boolean existsBySourceRoundId(UUID sourceRoundId);

    boolean existsBySourceRoundIdAndStatus(UUID sourceRoundId, FishRescueChallengeStatus status);
}
