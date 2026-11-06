package com.puzzlerealm.backend.rewards.repository;

import com.puzzlerealm.backend.rewards.domain.RewardItem;
import com.puzzlerealm.backend.rewards.entity.RewardRedemption;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RewardRedemptionRepository extends JpaRepository<RewardRedemption, UUID> {
    List<RewardRedemption> findByPlayerIdOrderByRedeemedAtDesc(UUID playerId);

    long countByPlayerId(UUID playerId);

    long countByPlayerIdAndItem(UUID playerId, RewardItem item);
}
