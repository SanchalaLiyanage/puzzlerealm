package com.puzzlerealm.backend.rewards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.rewards.domain.LedgerEntryType;
import com.puzzlerealm.backend.rewards.domain.PlayerRewardStats;
import com.puzzlerealm.backend.rewards.domain.RewardAchievement;
import com.puzzlerealm.backend.rewards.domain.RewardItem;
import com.puzzlerealm.backend.rewards.dto.RewardsDtos.CatalogItem;
import com.puzzlerealm.backend.rewards.dto.RewardsDtos.RewardsOverview;
import com.puzzlerealm.backend.rewards.entity.RewardLedgerEntry;
import com.puzzlerealm.backend.rewards.entity.RewardRedemption;
import com.puzzlerealm.backend.rewards.repository.RewardAchievementUnlockRepository;
import com.puzzlerealm.backend.rewards.repository.RewardLedgerRepository;
import com.puzzlerealm.backend.rewards.repository.RewardRedemptionRepository;
import com.puzzlerealm.backend.rewards.service.RewardAchievementService;
import com.puzzlerealm.backend.rewards.service.RewardsService;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Redemption rules: balance check, per-player limits, ledger bookkeeping and the event announcing a purchase. */
class RewardsServiceTest {
    private static final Instant NOW = Instant.parse("2026-06-10T12:00:00Z");
    private final UUID userId = UUID.randomUUID();
    private final UUID playerId = UUID.randomUUID();
    private final CurrentUserProvider current = mock(CurrentUserProvider.class);
    private final PlayerProfileRepository profiles = mock(PlayerProfileRepository.class);
    private final RewardLedgerRepository ledger = mock(RewardLedgerRepository.class);
    private final RewardRedemptionRepository redemptions = mock(RewardRedemptionRepository.class);
    private final RewardAchievementUnlockRepository unlocks = mock(RewardAchievementUnlockRepository.class);
    private final RewardAchievementService achievements = mock(RewardAchievementService.class);
    private final DomainEventOutboxService outbox = mock(DomainEventOutboxService.class);
    private final RewardsService service = new RewardsService(current, profiles, ledger, redemptions, unlocks,
            achievements, outbox, Clock.fixed(NOW, ZoneOffset.UTC));
    private final List<RewardRedemption> bought = new ArrayList<>();

    RewardsServiceTest() {
        PlayerProfile profile = mock(PlayerProfile.class);
        when(profile.getId()).thenReturn(playerId);
        when(current.userId()).thenReturn(userId);
        when(profiles.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(profiles.findByIdForUpdate(playerId)).thenReturn(Optional.of(profile));
        when(redemptions.save(any())).thenAnswer(i -> {
            RewardRedemption r = i.getArgument(0);
            bought.add(r);
            return r;
        });
        when(redemptions.findByPlayerIdOrderByRedeemedAtDesc(playerId)).thenAnswer(i -> List.copyOf(bought));
        when(redemptions.countByPlayerIdAndItem(eq(playerId), any()))
                .thenAnswer(i -> bought.stream().filter(r -> r.getItem() == i.getArgument(1)).count());
        when(unlocks.findByPlayerId(playerId)).thenReturn(List.of());
        when(achievements.statsFor(playerId)).thenReturn(new PlayerRewardStats(0, 0, 0, 0));
    }

    private void balance(long earned, long spent) {
        when(ledger.totalPoints(playerId, LedgerEntryType.EARN)).thenReturn(earned);
        when(ledger.totalPoints(playerId, LedgerEntryType.SPEND)).thenReturn(spent);
    }

    @Test
    void overviewDerivesTheBalanceAndMarksAffordableItems() {
        balance(4320, 500);
        RewardsOverview overview = service.overview();

        assertEquals(3820, overview.summary().availablePoints());
        assertEquals(4320, overview.summary().lifetimePoints());
        assertEquals(RewardItem.values().length, overview.catalog().size());
        assertTrue(overview.catalog().stream().allMatch(CatalogItem::affordable));
        assertEquals(RewardAchievement.values().length, overview.achievements().size());
        assertEquals(null, overview.summary().nextReward());
    }

    @Test
    void nextRewardIsTheCheapestOneThePlayerCannotAffordYet() {
        balance(600, 0);
        var next = service.overview().summary().nextReward();

        assertEquals("EXTRA_LIFE", next.code());
        assertEquals(150, next.pointsNeeded());
    }

    @Test
    void redeemSpendsPointsRecordsThePurchaseAndAnnouncesIt() {
        balance(1200, 0);
        RewardsOverview overview = service.redeem("hint_pack");

        verify(ledger).save(org.mockito.ArgumentMatchers
                .<RewardLedgerEntry>argThat(e -> e.getType() == LedgerEntryType.SPEND && e.getPoints() == 1000
                        && e.getPlayerId().equals(playerId)));
        verify(outbox).record(eq(EventTypes.REWARD_REDEEMED), eq("Player"), eq(playerId), any());
        verify(achievements).evaluate(playerId);
        assertEquals(1, bought.size());
        assertEquals(1, overview.summary().rewardsClaimed());
        assertEquals("HINT_PACK", overview.redemptions().get(0).code());
    }

    @Test
    void redeemRejectsAnInsufficientBalanceWithoutWriting() {
        balance(499, 0);

        InvalidGameStateException ex = assertThrows(InvalidGameStateException.class,
                () -> service.redeem("EXTRA_TIME"));

        assertTrue(ex.getMessage().contains("1 more points"));
        verify(ledger, never()).save(any());
        verify(outbox, never()).record(any(), any(), any(), any());
        assertTrue(bought.isEmpty());
    }

    @Test
    void spentPointsCountAgainstTheBalance() {
        balance(1000, 600);
        assertThrows(InvalidGameStateException.class, () -> service.redeem("EXTRA_TIME"));
    }

    @Test
    void aOnePerPlayerRewardCannotBeBoughtTwice() {
        balance(10_000, 0);
        service.redeem("PREMIUM_BADGE");

        assertThrows(InvalidGameStateException.class, () -> service.redeem("PREMIUM_BADGE"));
        assertEquals(1, bought.size());
        assertTrue(service.overview().catalog().stream().filter(c -> c.code().equals("PREMIUM_BADGE"))
                .findFirst().orElseThrow().limitReached());
    }

    @Test
    void consumableRewardsCanBeBoughtRepeatedly() {
        balance(10_000, 0);
        service.redeem("EXTRA_LIFE");
        service.redeem("EXTRA_LIFE");

        assertEquals(2, bought.size());
        assertFalse(service.overview().catalog().stream().filter(c -> c.code().equals("EXTRA_LIFE"))
                .findFirst().orElseThrow().limitReached());
    }

    @Test
    void anUnknownRewardCodeIsABadRequest() {
        assertThrows(IllegalArgumentException.class, () -> service.redeem("FREE_MONEY"));
        verify(ledger, never()).save(any());
    }

    @Test
    void achievementProgressIsCappedAtTheTarget() {
        PlayerRewardStats stats = new PlayerRewardStats(7_500, 25, 0, 0);

        assertEquals(1_000, RewardAchievement.RISING_STAR.progress(stats));
        assertTrue(RewardAchievement.PUZZLE_MASTER.reachedBy(stats));
        assertTrue(RewardAchievement.TEN_WINS.reachedBy(stats));
        assertFalse(RewardAchievement.OCEAN_EXPLORER.reachedBy(stats));
        assertEquals(0, RewardAchievement.TREASURE_HUNTER.progress(stats));
    }
}
