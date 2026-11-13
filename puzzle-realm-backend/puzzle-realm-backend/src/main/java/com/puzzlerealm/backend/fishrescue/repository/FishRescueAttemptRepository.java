package com.puzzlerealm.backend.fishrescue.repository;

import com.puzzlerealm.backend.fishrescue.entity.FishRescueAttempt;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FishRescueAttemptRepository extends JpaRepository<FishRescueAttempt, UUID> {
    Optional<FishRescueAttempt> findByChallengeIdAndRequestId(UUID c, UUID r);
}
