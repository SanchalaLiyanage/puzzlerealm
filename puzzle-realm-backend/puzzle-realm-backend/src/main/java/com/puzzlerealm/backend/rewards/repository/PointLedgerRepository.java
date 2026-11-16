package com.puzzlerealm.backend.rewards.repository;

import com.puzzlerealm.backend.rewards.domain.LedgerEntryType;
import com.puzzlerealm.backend.rewards.entity.PointLedgerEntry;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PointLedgerRepository extends JpaRepository<PointLedgerEntry, UUID> {
    /** One outbox delivery credits at most once, however often it is redelivered. */
    boolean existsByEventId(UUID eventId);

    long countByPlayerIdAndType(UUID playerId, LedgerEntryType type);

    long countByPlayerIdAndTypeAndSource(UUID playerId, LedgerEntryType type, String source);

    /** How many times a player bought one reward (SPEND rows carry the reward code). */
    long countByPlayerIdAndTypeAndRewardCode(UUID playerId, LedgerEntryType type, String rewardCode);

    List<PointLedgerEntry> findByPlayerIdAndTypeOrderByOccurredAtDesc(UUID playerId, LedgerEntryType type);

    @Query("select coalesce(sum(e.points), 0) from PointLedgerEntry e where e.playerId = :playerId and e.type = :type")
    long totalPoints(@Param("playerId") UUID playerId, @Param("type") LedgerEntryType type);
}
