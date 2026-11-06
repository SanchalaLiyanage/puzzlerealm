package com.puzzlerealm.backend.game.service;

import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;

/**
 * Port owned by the game module: "may this expired round be recovered?".
 *
 * <p>The game module decides <em>when</em> to ask, but not <em>how</em> the answer is computed.
 * Fish Rescue provides the implementation, so dependencies point from fishrescue to game only
 * (dependency inversion) and the two packages no longer form a cycle.
 */
public interface RecoveryEligibilityPolicy {
    boolean eligible(GameSession session, GameRound round);
}
