package com.puzzlerealm.backend.fishrescue.service;

import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.service.RecoveryEligibilityPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Fish Rescue's recovery rules, plugged into the game module through {@link RecoveryEligibilityPolicy}. */
@Service
public class FishRescueEligibilityService implements RecoveryEligibilityPolicy {
    private final int maxRecoveries;

    public FishRescueEligibilityService(@Value("${app.fish-rescue.max-recoveries:1}") int maxRecoveries) {
        this.maxRecoveries = maxRecoveries;
    }

    @Override
    public boolean eligible(GameSession session, GameRound round) {
        boolean supportedGame = session.getGameType() == GameType.CODEBREAK
                || session.getGameType() == GameType.WORD_SCRAMBLE;
        return maxRecoveries > 0
                && supportedGame
                && session.getStatus() == GameSessionStatus.ACTIVE
                && session.getRemainingLives() > 0
                && round.getStatus() == GameRoundStatus.EXPIRED
                && session.getRecoveryCount() < maxRecoveries;
    }
}
