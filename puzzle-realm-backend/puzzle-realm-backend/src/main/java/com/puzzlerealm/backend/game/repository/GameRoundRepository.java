package com.puzzlerealm.backend.game.repository;

import com.puzzlerealm.backend.game.entity.GameRound;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameRoundRepository extends JpaRepository<GameRound, UUID> {
    Optional<GameRound> findTopByGameSessionIdOrderByRoundNumberDesc(UUID sessionId);
}
