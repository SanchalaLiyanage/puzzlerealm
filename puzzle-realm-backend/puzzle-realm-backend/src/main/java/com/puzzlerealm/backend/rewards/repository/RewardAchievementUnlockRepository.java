package com.puzzlerealm.backend.rewards.repository;

import com.puzzlerealm.backend.rewards.entity.RewardAchievementUnlock;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RewardAchievementUnlockRepository extends JpaRepository<RewardAchievementUnlock, UUID> {
    List<RewardAchievementUnlock> findByPlayerId(UUID playerId);
}
