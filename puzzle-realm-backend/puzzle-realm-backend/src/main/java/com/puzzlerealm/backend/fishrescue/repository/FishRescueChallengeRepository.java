package com.puzzlerealm.backend.fishrescue.repository;

import com.puzzlerealm.backend.fishrescue.entity.FishRescueChallenge;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Fish Rescue rows of {@code challenges}. A row exists from the moment its reservation is taken, so callers that mean
 * "an issued challenge" must also check {@link FishRescueChallenge#isIssued()}.
 */
public interface FishRescueChallengeRepository extends JpaRepository<FishRescueChallenge, UUID> {
    Optional<FishRescueChallenge> findByIdAndPlayerId(UUID id, UUID playerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from FishRescueChallenge c where c.id=:id and c.player.id=:player")
    Optional<FishRescueChallenge> findByIdAndPlayerIdForUpdate(@Param("id") UUID id,
            @Param("player") UUID player);

    /** The reservation or challenge for a source round; there is at most one (unique per round). */
    Optional<FishRescueChallenge> findBySourceRoundId(UUID sourceRoundId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from FishRescueChallenge c where c.sourceRound.id=:id")
    Optional<FishRescueChallenge> findBySourceRoundIdForUpdate(@Param("id") UUID sourceRoundId);
}
