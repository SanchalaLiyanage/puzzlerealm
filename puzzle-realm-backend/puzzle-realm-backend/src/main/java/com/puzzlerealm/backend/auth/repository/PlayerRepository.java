package com.puzzlerealm.backend.auth.repository;

import com.puzzlerealm.backend.auth.entity.Player;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlayerRepository extends JpaRepository<Player, UUID> {
    /** Lookup by the account id the session carries. */
    Optional<Player> findByUserId(UUID userId);

    Optional<Player> findByEmail(String email);

    Optional<Player> findByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Player p where p.id = :id")
    Optional<Player> findByIdForUpdate(@Param("id") UUID id);
}
