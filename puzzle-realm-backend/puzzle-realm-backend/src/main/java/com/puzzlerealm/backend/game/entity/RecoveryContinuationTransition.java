package com.puzzlerealm.backend.game.entity;

import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.game.domain.GameType;
import java.time.Duration;
import java.time.Instant;

/** Package-private foundation for Task 6.5's atomic reward-finalization transaction. */
public final class RecoveryContinuationTransition {
    private RecoveryContinuationTransition() {
    }

    public static void resume(GameSession session, GameRound round, Instant now, Duration rewardDuration,
            Duration maximumDuration) {
        resume(session, round, now, rewardDuration, maximumDuration, 0);
    }

    /** {@code bonusAttempts} is applied only when the round ended because guesses ran out. */
    public static void resume(GameSession session, GameRound round, Instant now, Duration rewardDuration,
            Duration maximumDuration, int bonusAttempts) {
        if (session.getGameType() != GameType.CODEBREAK && session.getGameType() != GameType.WORD_SCRAMBLE)
            throw new InvalidGameStateException("Recovery is unsupported for this game type");
        if (!session.getId().equals(round.getGameSessionId()))
            throw new InvalidGameStateException("Round does not belong to session");
        if (!round.getId().equals(session.getRecoverySourceRoundId()))
            throw new InvalidGameStateException("Round is not the recovery source");
        if (rewardDuration == null || rewardDuration.isZero() || rewardDuration.isNegative()
                || maximumDuration == null || rewardDuration.compareTo(maximumDuration) > 0)
            throw new IllegalArgumentException("Invalid recovery duration");
        round.resumeAfterRecovery(now, rewardDuration);
        session.resumeAfterRecovery(round.getId());
        if (round.isAttemptsExhausted())
            round.grantBonusAttempts(bonusAttempts);
        round.consumeRecoveryEligibility();
        session.consumeRecovery();
    }
}
