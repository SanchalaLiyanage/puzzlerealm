package com.puzzlerealm.backend.game.service;

import com.puzzlerealm.backend.game.entity.*;
import java.time.Instant;
import org.springframework.stereotype.Service;

/** Shared lifecycle transition; game-specific scoring remains outside this service. */
@Service
public class GameRoundCompletionService {
    public void complete(GameSession session, GameRound round, Instant now) {
        round.solve(now);
        session.complete();
    }
}
