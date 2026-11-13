package com.puzzlerealm.backend.game.entity;

import static org.junit.jupiter.api.Assertions.*;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.game.domain.*;
import java.time.Instant;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GameSessionTest {
    @Test
    void thirdLostLifeCompletesAnActiveSession() {
        GameSession session = new GameSession(UUID.randomUUID(), GameType.CODEBREAK, Difficulty.EASY,
                Instant.EPOCH, Instant.MAX);
        session.loseLife();
        session.loseLife();
        session.loseLife();
        assertEquals(GameSessionStatus.COMPLETED, session.getStatus());
        assertEquals(0, session.getRemainingLives());
        assertThrows(InvalidGameStateException.class, () -> session.awardScore(1));
    }

    @Test
    void deadlineExpiresOnlyActiveSession() {
        GameSession session = new GameSession(UUID.randomUUID(), GameType.CODEBREAK, Difficulty.EASY,
                Instant.EPOCH, Instant.EPOCH);
        session.expireIfDue(Instant.EPOCH);
        assertEquals(GameSessionStatus.RECOVERY_PENDING, session.getStatus());
    }

    @Test
    void recoveryTransitionReactivatesOriginalCodebreakRoundWithoutResettingAttempts() {
        Instant now = Instant.parse("2026-11-03T00:00:00Z");
        GameSession session = new GameSession(UUID.randomUUID(), GameType.CODEBREAK, Difficulty.EASY, now,
                now.plusSeconds(600));
        GameRound round = new GameRound(session.getId(), 1);
        round.activate(now, Duration.ofSeconds(30));
        round.recordAttempt();
        round.expire(now.plusSeconds(30));
        round.grantRecoveryEligibility();
        session.offerRecovery(round.getId());
        RecoveryContinuationTransition.resume(session, round, now.plusSeconds(40), Duration.ofSeconds(45),
                Duration.ofMinutes(2));
        assertEquals(GameSessionStatus.ACTIVE, session.getStatus());
        assertEquals(GameRoundStatus.ACTIVE, round.getStatus());
        assertEquals(1, round.getAttemptsUsed());
        assertEquals(now.plusSeconds(85), round.getDeadlineAt());
        assertEquals(now, round.getStartedAt());
        assertThrows(InvalidGameStateException.class, () -> RecoveryContinuationTransition.resume(session,
                round, now.plusSeconds(41), Duration.ofSeconds(45), Duration.ofMinutes(2)));
    }

    @Test
    void recoveryTransitionSupportsWordScrambleAndRejectsUnsafeInputs() {
        Instant now = Instant.EPOCH;
        GameSession session = new GameSession(UUID.randomUUID(), GameType.WORD_SCRAMBLE, Difficulty.EASY, now,
                now.plusSeconds(600));
        GameRound round = new GameRound(session.getId(), 1);
        round.activate(now, Duration.ZERO);
        round.expire(now);
        round.grantRecoveryEligibility();
        session.offerRecovery(round.getId());
        assertThrows(IllegalArgumentException.class, () -> RecoveryContinuationTransition.resume(session,
                round, now, Duration.ZERO, Duration.ofMinutes(1)));
        assertThrows(IllegalArgumentException.class, () -> RecoveryContinuationTransition.resume(session,
                round, now, Duration.ofMinutes(2), Duration.ofMinutes(1)));
        RecoveryContinuationTransition.resume(session, round, now, Duration.ofSeconds(30),
                Duration.ofMinutes(1));
        assertEquals(GameRoundStatus.ACTIVE, round.getStatus());
    }
}
