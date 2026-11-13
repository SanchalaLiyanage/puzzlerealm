package com.puzzlerealm.backend.fishrescue.repository;

import com.puzzlerealm.backend.fishrescue.domain.FishRescueReservationStatus;
import com.puzzlerealm.backend.fishrescue.entity.FishRescueChallengeReservation;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface FishRescueChallengeReservationRepository
        extends JpaRepository<FishRescueChallengeReservation, UUID> {
    Optional<FishRescueChallengeReservation> findBySourceRoundId(UUID id);

    List<FishRescueChallengeReservation> findByGameSessionId(UUID id);

    Optional<FishRescueChallengeReservation> findByReservationToken(UUID token);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from FishRescueChallengeReservation r where r.sourceRound.id=:id")
    Optional<FishRescueChallengeReservation> findBySourceRoundIdForUpdate(@Param("id") UUID id);

    List<FishRescueChallengeReservation> findByStatusAndLeaseExpiresAtBefore(
            FishRescueReservationStatus status, Instant time);
}
