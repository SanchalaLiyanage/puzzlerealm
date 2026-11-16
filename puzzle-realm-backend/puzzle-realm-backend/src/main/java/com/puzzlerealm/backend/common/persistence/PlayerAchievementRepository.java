package com.puzzlerealm.backend.common.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerAchievementRepository extends JpaRepository<PlayerAchievement, UUID> {
    /** A module asks only for its own achievement codes. */
    List<PlayerAchievement> findByPlayerIdAndCodeIn(UUID playerId, Collection<String> codes);

    boolean existsByPlayerIdAndCode(UUID playerId, String code);
}
