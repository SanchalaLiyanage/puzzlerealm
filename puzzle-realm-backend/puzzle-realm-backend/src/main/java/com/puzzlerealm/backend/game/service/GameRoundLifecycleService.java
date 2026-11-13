package com.puzzlerealm.backend.game.service;

import com.puzzlerealm.backend.common.exception.*;
import com.puzzlerealm.backend.game.entity.*;
import com.puzzlerealm.backend.game.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GameRoundLifecycleService {
    private final GameRoundRepository rounds;
    private final GameSessionRepository sessions;
    private final Clock clock;

    public GameRoundLifecycleService(GameRoundRepository r, GameSessionRepository s, Clock c) {
        rounds = r;
        sessions = s;
        clock = c;
    }

    @Transactional
    public GameRound createPreparing(GameSession s, Duration duration) {
        return rounds.save(new GameRound(s.getId(), 1));
    }

    @Transactional
    public GameRound activate(UUID id, Duration duration) {
        GameRound r = rounds.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Round was not found"));
        r.activate(clock.instant(), duration);
        return r;
    }

    @Transactional(readOnly = true)
    public GameRound current(GameSession s) {
        return rounds.findTopByGameSessionIdOrderByRoundNumberDesc(s.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Round was not found"));
    }
}
