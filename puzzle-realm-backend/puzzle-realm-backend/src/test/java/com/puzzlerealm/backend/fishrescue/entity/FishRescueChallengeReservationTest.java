package com.puzzlerealm.backend.fishrescue.entity;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueReservationStatus;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FishRescueChallengeReservationTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void providerFailureCanBeRetriedWithANewLeaseAndToken() {
        FishRescueChallengeReservation reservation = newReservation();
        UUID firstToken = reservation.getReservationToken();

        reservation.providerFailed("UPSTREAM_TIMEOUT", NOW.plusSeconds(1));
        reservation.reclaim(NOW.plusSeconds(2), NOW.plusSeconds(62));

        assertEquals(FishRescueReservationStatus.RESERVED, reservation.getStatus());
        assertEquals(2, reservation.getAttemptNumber());
        assertNotEquals(firstToken, reservation.getReservationToken());
        assertEquals(NOW.plusSeconds(62), reservation.getLeaseExpiresAt());
        assertNull(reservation.getLastFailureCode());
    }

    @Test
    void expiredReservationCanBeReclaimedButLiveReservationCannot() {
        FishRescueChallengeReservation reservation = newReservation();

        assertThrows(InvalidGameStateException.class,
                () -> reservation.reclaim(NOW.plusSeconds(10), NOW.plusSeconds(70)));

        reservation.reclaim(NOW.plusSeconds(61), NOW.plusSeconds(121));

        assertEquals(FishRescueReservationStatus.RESERVED, reservation.getStatus());
        assertEquals(2, reservation.getAttemptNumber());
    }

    @Test
    void completedReservationCannotBeReclaimedOrFailed() {
        FishRescueChallengeReservation reservation = newReservation();
        reservation.complete(NOW.plusSeconds(1));

        assertEquals(FishRescueReservationStatus.COMPLETED, reservation.getStatus());
        assertThrows(InvalidGameStateException.class,
                () -> reservation.reclaim(NOW.plusSeconds(61), NOW.plusSeconds(121)));
        assertThrows(InvalidGameStateException.class,
                () -> reservation.providerFailed("UPSTREAM_TIMEOUT", NOW.plusSeconds(2)));
    }

    private FishRescueChallengeReservation newReservation() {
        User user = new User("player@example.test", "player", "encoded", NOW);
        PlayerProfile player = new PlayerProfile(user, NOW);
        GameSession session = new GameSession(
                player.getId(), GameType.CODEBREAK, Difficulty.EASY, NOW, NOW.plusSeconds(600));
        GameRound round = new GameRound(session.getId(), 1);
        return new FishRescueChallengeReservation(session, round, player, NOW, NOW.plusSeconds(60));
    }
}
