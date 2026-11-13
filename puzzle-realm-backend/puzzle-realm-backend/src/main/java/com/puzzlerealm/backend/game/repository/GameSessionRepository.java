package com.puzzlerealm.backend.game.repository;

import com.puzzlerealm.backend.game.entity.GameSession;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameSessionRepository extends JpaRepository<GameSession, UUID> {
    java.util.Optional<GameSession> findByIdAndPlayerId(UUID id, UUID playerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select s from GameSession s where s.id=:id and s.playerId=:playerId")
    java.util.Optional<GameSession> findByIdAndPlayerIdForUpdate(@Param("id") UUID id,
            @Param("playerId") UUID playerId);

    java.util.Optional<GameSession> findTopByPlayerIdAndStatusInOrderByStartedAtDesc(UUID playerId,
            java.util.Collection<com.puzzlerealm.backend.game.domain.GameSessionStatus> statuses);
}
