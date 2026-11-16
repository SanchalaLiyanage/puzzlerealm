package com.puzzlerealm.backend.fishrescue.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The reservation phase of a Fish Rescue row (before the Fish Game API has produced a puzzle). */
class FishRescueChallengeReservationTest {
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void aNewReservationHoldsALeaseAndIsNotYetAChallenge() {
        FishRescueChallenge row = newReservation();

        assertEquals(FishRescueChallengeStatus.RESERVED, row.getStatus());
        assertFalse(row.isIssued());
        assertEquals(1, row.getReservationAttempt());
        assertEquals(NOW.plusSeconds(60), row.getLeaseExpiresAt());
        assertNull(row.getImageUrl());
        assertThrows(InvalidGameStateException.class, row::getExpectedFishCount);
    }

    @Test
    void providerFailureCanBeRetriedWithANewLeaseAndToken() {
        FishRescueChallenge row = newReservation();
        UUID firstToken = row.getReservationToken();

        row.providerFailed("UPSTREAM_TIMEOUT", NOW.plusSeconds(1));
        assertEquals(FishRescueChallengeStatus.PROVIDER_FAILED, row.getStatus());
        row.reclaim(NOW.plusSeconds(2), NOW.plusSeconds(62));

        assertEquals(FishRescueChallengeStatus.RESERVED, row.getStatus());
        assertEquals(2, row.getReservationAttempt());
        assertNotEquals(firstToken, row.getReservationToken());
        assertEquals(NOW.plusSeconds(62), row.getLeaseExpiresAt());
        assertNull(row.getLastFailureCode());
    }

    @Test
    void expiredReservationCanBeReclaimedButLiveReservationCannot() {
        FishRescueChallenge row = newReservation();

        assertThrows(InvalidGameStateException.class, () -> row.reclaim(NOW.plusSeconds(10), NOW.plusSeconds(70)));
        row.reclaim(NOW.plusSeconds(61), NOW.plusSeconds(121));

        assertEquals(FishRescueChallengeStatus.RESERVED, row.getStatus());
        assertEquals(2, row.getReservationAttempt());
    }

    @Test
    void activatingTurnsTheReservationIntoTheChallengeAndEndsTheReservationPhase() {
        FishRescueChallenge row = newReservation();

        row.activate("https://example.test/fish.png", 4, 2, NOW.plusSeconds(5), NOW.plusSeconds(65));

        assertEquals(FishRescueChallengeStatus.ACTIVE, row.getStatus());
        assertTrue(row.isIssued());
        assertEquals(4, row.getExpectedFishCount());
        assertEquals(NOW.plusSeconds(65), row.getExpiresAt());
        assertThrows(InvalidGameStateException.class,
                () -> row.reclaim(NOW.plusSeconds(61), NOW.plusSeconds(121)));
        assertThrows(InvalidGameStateException.class,
                () -> row.providerFailed("UPSTREAM_TIMEOUT", NOW.plusSeconds(6)));
        assertThrows(InvalidGameStateException.class,
                () -> row.activate("https://example.test/other.png", 1, 1, NOW.plusSeconds(7), NOW.plusSeconds(70)));
    }

    @Test
    void aFailedReservationCannotBeActivatedUntilReclaimed() {
        FishRescueChallenge row = newReservation();
        row.providerFailed("UPSTREAM_TIMEOUT", NOW.plusSeconds(1));

        assertThrows(InvalidGameStateException.class,
                () -> row.activate("https://example.test/fish.png", 4, 2, NOW.plusSeconds(2), NOW.plusSeconds(62)));
    }

    private FishRescueChallenge newReservation() {
        Player player = new Player("player@example.test", "player", "encoded", NOW);
        GameSession session = new GameSession(player.getId(), GameType.CODEBREAK, Difficulty.EASY, NOW,
                NOW.plusSeconds(600));
        GameRound round = new GameRound(session.getId(), 1);
        return FishRescueChallenge.reserve(player, session, round, NOW, NOW.plusSeconds(60));
    }
}
