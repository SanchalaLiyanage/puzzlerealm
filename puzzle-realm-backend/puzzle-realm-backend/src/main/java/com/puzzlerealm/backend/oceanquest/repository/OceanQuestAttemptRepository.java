package com.puzzlerealm.backend.oceanquest.repository;

import com.puzzlerealm.backend.oceanquest.entity.OceanQuestAttempt;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OceanQuestAttemptRepository extends JpaRepository<OceanQuestAttempt, UUID> {
    Optional<OceanQuestAttempt> findByChallengeIdAndRequestId(UUID challengeId, UUID requestId);
}
