package com.puzzlerealm.backend.rewards.service;

import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.auth.repository.PlayerRepository;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.event.model.RewardEvents.Redeemed;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.common.persistence.PlayerAchievement;
import com.puzzlerealm.backend.common.persistence.PlayerAchievementRepository;
import com.puzzlerealm.backend.rewards.entity.PointLedgerEntry;
import com.puzzlerealm.backend.rewards.repository.PointLedgerRepository;
import com.puzzlerealm.backend.rewards.domain.LedgerEntryType;
import com.puzzlerealm.backend.rewards.domain.PlayerRewardStats;
import com.puzzlerealm.backend.rewards.domain.RewardAchievement;
import com.puzzlerealm.backend.rewards.domain.RewardItem;
import com.puzzlerealm.backend.rewards.dto.RewardsDtos.Achievement;
import com.puzzlerealm.backend.rewards.dto.RewardsDtos.CatalogItem;
import com.puzzlerealm.backend.rewards.dto.RewardsDtos.NextReward;
import com.puzzlerealm.backend.rewards.dto.RewardsDtos.Redemption;
import com.puzzlerealm.backend.rewards.dto.RewardsDtos.RewardsOverview;
import com.puzzlerealm.backend.rewards.dto.RewardsDtos.Summary;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reward store use cases. The caller is always the signed-in player (virtual identity from the session cookie) and is
 * never taken from a request parameter, so one player cannot read or spend another player's points.
 */
@Service
public class RewardsService {

    private final CurrentUserProvider current;
    private final PlayerRepository players;
    private final PointLedgerRepository ledger;
    private final PlayerAchievementRepository unlocks;
    private final RewardAchievementService achievements;
    private final DomainEventOutboxService outbox;
    private final Clock clock;

    public RewardsService(CurrentUserProvider current, PlayerRepository players,
            PointLedgerRepository ledger, PlayerAchievementRepository unlocks,
            RewardAchievementService achievements,
            DomainEventOutboxService outbox, Clock clock) {
        this.current = current;
        this.players = players;
        this.ledger = ledger;
        this.unlocks = unlocks;
        this.achievements = achievements;
        this.outbox = outbox;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public RewardsOverview overview() {
        return buildOverview(profile().getId());
    }

    /**
     * Buys a reward. The player's profile row is locked first, so concurrent redemptions (two tabs, a double click)
     * run one after the other and the balance check always sees the previous purchase.
     */
    @Transactional
    public RewardsOverview redeem(String rewardCode) {
        RewardItem item = RewardItem.fromCode(rewardCode);
        UUID playerId = profile().getId();
        players.findByIdForUpdate(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"));

        int owned = (int) ledger.countByPlayerIdAndTypeAndRewardCode(playerId, LedgerEntryType.SPEND, item.name());
        if (item.limitPerPlayer() > 0 && owned >= item.limitPerPlayer()) {
            throw new InvalidGameStateException(item.title() + " is already in your collection");
        }
        long available = availablePoints(playerId);
        if (available < item.cost()) {
            throw new InvalidGameStateException(
                    "You need " + (item.cost() - available) + " more points to redeem " + item.title());
        }

        Instant now = clock.instant();
        PointLedgerEntry redemption = ledger.save(PointLedgerEntry.redeemed(playerId, item, now));
        outbox.record(EventTypes.REWARD_REDEEMED, "Player", playerId,
                new Redeemed(redemption.getId(), playerId, item.name(), item.cost(), now));
        achievements.evaluate(playerId);
        return buildOverview(playerId);
    }

    private Player profile() {
        return players.findByUserId(current.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"));
    }

    private long availablePoints(UUID playerId) {
        return ledger.totalPoints(playerId, LedgerEntryType.EARN)
                - ledger.totalPoints(playerId, LedgerEntryType.SPEND);
    }

    private RewardsOverview buildOverview(UUID playerId) {
        long earned = ledger.totalPoints(playerId, LedgerEntryType.EARN);
        long available = earned - ledger.totalPoints(playerId, LedgerEntryType.SPEND);
        List<PointLedgerEntry> bought = ledger.findByPlayerIdAndTypeOrderByOccurredAtDesc(playerId,
                LedgerEntryType.SPEND);
        Map<RewardItem, Integer> ownedByItem = new EnumMap<>(RewardItem.class);
        bought.forEach(r -> ownedByItem.merge(RewardItem.valueOf(r.getRewardCode()), 1, Integer::sum));

        List<CatalogItem> catalog = Arrays.stream(RewardItem.values()).map(item -> {
            int owned = ownedByItem.getOrDefault(item, 0);
            boolean limitReached = item.limitPerPlayer() > 0 && owned >= item.limitPerPlayer();
            return new CatalogItem(item.name(), item.title(), item.description(), item.icon(), item.cost(),
                    !limitReached && available >= item.cost(), limitReached, owned);
        }).toList();

        PlayerRewardStats stats = achievements.statsFor(playerId);
        Map<RewardAchievement, Instant> unlockedAt = new EnumMap<>(RewardAchievement.class);
        for (PlayerAchievement unlock : unlocks.findByPlayerIdAndCodeIn(playerId, RewardAchievementService.CODES))
            unlockedAt.put(RewardAchievement.valueOf(unlock.getCode()), unlock.getUnlockedAt());
        List<Achievement> achievementViews = Arrays.stream(RewardAchievement.values())
                .map(a -> new Achievement(a.name(), a.title(), a.description(), a.icon(),
                        unlockedAt.containsKey(a), unlockedAt.get(a), a.progress(stats), a.target()))
                .toList();

        Summary summary = new Summary(available, earned, bought.size(), unlockedAt.size(),
                RewardAchievement.values().length, nextReward(available, ownedByItem).orElse(null));
        List<Redemption> history = bought.stream()
                .map(r -> {
                    RewardItem item = RewardItem.valueOf(r.getRewardCode());
                    return new Redemption(r.getId(), item.name(), item.title(), item.icon(), r.getPoints(),
                            r.getOccurredAt());
                })
                .toList();
        return new RewardsOverview(summary, catalog, history, achievementViews);
    }

    /** The cheapest purchasable reward the player cannot afford yet; empty when everything available is affordable. */
    private Optional<NextReward> nextReward(long available, Map<RewardItem, Integer> ownedByItem) {
        return Arrays.stream(RewardItem.values())
                .filter(i -> i.limitPerPlayer() == 0 || ownedByItem.getOrDefault(i, 0) < i.limitPerPlayer())
                .filter(i -> i.cost() > available)
                .min(Comparator.comparingInt(RewardItem::cost))
                .map(i -> new NextReward(i.name(), i.title(), i.cost(), i.cost() - available));
    }
}
