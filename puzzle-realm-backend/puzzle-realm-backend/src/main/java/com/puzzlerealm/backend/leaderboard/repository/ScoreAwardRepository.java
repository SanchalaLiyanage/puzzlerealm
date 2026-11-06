package com.puzzlerealm.backend.leaderboard.repository;

import com.puzzlerealm.backend.leaderboard.entity.ScoreAward;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoreAwardRepository extends JpaRepository<ScoreAward, UUID> {
    boolean existsByEventId(UUID eventId);
}
