package com.puzzlerealm.backend.rewards.service;

import com.puzzlerealm.backend.event.model.RewardEvents.AchievementUnlocked;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.common.persistence.PlayerAchievement;
import com.puzzlerealm.backend.common.persistence.PlayerAchievementRepository;
import com.puzzlerealm.backend.rewards.repository.PointLedgerRepository;
import com.puzzlerealm.backend.rewards.domain.LedgerEntryType;
import com.puzzlerealm.backend.rewards.domain.PlayerRewardStats;
import com.puzzlerealm.backend.rewards.domain.RewardAchievement;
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
    /** The achievement codes this module owns; Ocean Quest has its own, in the same table. */
    static final java.util.List<String> CODES = java.util.Arrays.stream(RewardAchievement.values())
            .map(Enum::name).toList();

    private final PointLedgerRepository ledger;
    private final PlayerAchievementRepository unlocks;
    private final DomainEventOutboxService outbox;
    private final Clock clock;

    public RewardAchievementService(PointLedgerRepository ledger, PlayerAchievementRepository unlocks,
             DomainEventOutboxService outbox, Clock clock) {
        this.ledger = ledger;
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
                ledger.countByPlayerIdAndType(playerId, LedgerEntryType.SPEND));
    }

    /** Unlocks every achievement the player now qualifies for and returns the newly unlocked ones. */
    @Transactional
    public Set<RewardAchievement> evaluate(UUID playerId) {
        Set<RewardAchievement> already = EnumSet.noneOf(RewardAchievement.class);
        unlocks.findByPlayerIdAndCodeIn(playerId, CODES)
                .forEach(u -> already.add(RewardAchievement.valueOf(u.getCode())));
        PlayerRewardStats stats = statsFor(playerId);
        Set<RewardAchievement> fresh = EnumSet.noneOf(RewardAchievement.class);
        Instant now = clock.instant();
        for (RewardAchievement achievement : RewardAchievement.values()) {
            if (already.contains(achievement) || !achievement.reachedBy(stats))
                continue;
            unlocks.save(new PlayerAchievement(playerId, achievement.name(), now));
            outbox.record(EventTypes.REWARD_ACHIEVEMENT_UNLOCKED, "Player", playerId,
                    new AchievementUnlocked(playerId, achievement.name(), now));
            fresh.add(achievement);
        }
        return fresh;
    }
}
