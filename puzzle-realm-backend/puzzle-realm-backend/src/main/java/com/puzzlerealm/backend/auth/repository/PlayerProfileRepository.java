package com.puzzlerealm.backend.auth.repository;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlayerProfileRepository extends JpaRepository<PlayerProfile, UUID> {
  Optional<PlayerProfile> findByUserId(UUID userId);

  Optional<PlayerProfile> findByUserUsername(String username);

  /**
   * Row lock used to serialise operations that spend a player's points (two tabs must not overspend
   * the same balance).
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from PlayerProfile p where p.id = :id")
  Optional<PlayerProfile> findByIdForUpdate(@Param("id") UUID id);
}
