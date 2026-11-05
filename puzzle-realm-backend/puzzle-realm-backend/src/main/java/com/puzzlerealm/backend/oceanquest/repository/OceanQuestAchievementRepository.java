package com.puzzlerealm.backend.oceanquest.repository;

import com.puzzlerealm.backend.oceanquest.entity.OceanQuestAchievementUnlock;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OceanQuestAchievementRepository extends JpaRepository<OceanQuestAchievementUnlock, UUID> {
    List<OceanQuestAchievementUnlock> findByPlayerId(UUID playerId);

    boolean existsByPlayerIdAndCode(UUID playerId, String code);
}
