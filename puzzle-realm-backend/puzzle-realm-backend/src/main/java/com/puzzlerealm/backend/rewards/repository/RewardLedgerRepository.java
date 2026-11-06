package com.puzzlerealm.backend.rewards.repository;

import com.puzzlerealm.backend.rewards.domain.LedgerEntryType;
import com.puzzlerealm.backend.rewards.entity.RewardLedgerEntry;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RewardLedgerRepository extends JpaRepository<RewardLedgerEntry, UUID> {
    boolean existsByEventId(UUID eventId);

    long countByPlayerIdAndType(UUID playerId, LedgerEntryType type);

    long countByPlayerIdAndTypeAndSource(UUID playerId, LedgerEntryType type, String source);

    @Query("select coalesce(sum(e.points), 0) from RewardLedgerEntry e where e.playerId = :playerId and e.type = :type")
    long totalPoints(@Param("playerId") UUID playerId, @Param("type") LedgerEntryType type);
}
