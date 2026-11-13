package com.puzzlerealm.backend.rewards.service;

import com.puzzlerealm.backend.event.model.RewardEvents.AchievementUnlocked;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.rewards.domain.LedgerEntryType;
import com.puzzlerealm.backend.rewards.domain.PlayerRewardStats;
import com.puzzlerealm.backend.rewards.domain.RewardAchievement;
import com.puzzlerealm.backend.rewards.entity.RewardAchievementUnlock;
import com.puzzlerealm.backend.rewards.repository.RewardAchievementUnlockRepository;
import com.puzzlerealm.backend.rewards.repository.RewardLedgerRepository;
import com.puzzlerealm.backend.rewards.repository.RewardRedemptionRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Evaluates the achievement rules for one player. It runs inside the caller's transaction (event consumer or
 * redemption), so an unlock and the outbox event announcing it commit together with the change that caused it.
 */
@Service
public class RewardAchievementService {
    static final String OCEAN_QUEST_SOURCE = "OCEAN_QUEST";

    private final RewardLedgerRepository ledger;
    private final RewardRedemptionRepository redemptions;
    private final RewardAchievementUnlockRepository unlocks;
    private final DomainEventOutboxService outbox;
    private final Clock clock;

    public RewardAchievementService(RewardLedgerRepository ledger, RewardRedemptionRepository redemptions,
            RewardAchievementUnlockRepository unlocks, DomainEventOutboxService outbox, Clock clock) {
        this.ledger = ledger;
        this.redemptions = redemptions;
        this.unlocks = unlocks;
        this.outbox = outbox;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PlayerRewardStats statsFor(UUID playerId) {
        return new PlayerRewardStats(
                ledger.totalPoints(playerId, LedgerEntryType.EARN),
                ledger.countByPlayerIdAndType(playerId, LedgerEntryType.EARN),
                ledger.countByPlayerIdAndTypeAndSource(playerId, LedgerEntryType.EARN, OCEAN_QUEST_SOURCE),
                redemptions.countByPlayerId(playerId));
    }

    /** Unlocks every achievement the player now qualifies for and returns the newly unlocked ones. */
    @Transactional
    public Set<RewardAchievement> evaluate(UUID playerId) {
        Set<RewardAchievement> already = EnumSet.noneOf(RewardAchievement.class);
        unlocks.findByPlayerId(playerId).forEach(u -> already.add(u.getCode()));
        PlayerRewardStats stats = statsFor(playerId);
        Set<RewardAchievement> fresh = EnumSet.noneOf(RewardAchievement.class);
        Instant now = clock.instant();
        for (RewardAchievement achievement : RewardAchievement.values()) {
            if (already.contains(achievement) || !achievement.reachedBy(stats))
                continue;
            unlocks.save(new RewardAchievementUnlock(playerId, achievement, now));
            outbox.record(EventTypes.REWARD_ACHIEVEMENT_UNLOCKED, "Player", playerId,
                    new AchievementUnlocked(playerId, achievement.name(), now));
            fresh.add(achievement);
        }
        return fresh;
    }
}
