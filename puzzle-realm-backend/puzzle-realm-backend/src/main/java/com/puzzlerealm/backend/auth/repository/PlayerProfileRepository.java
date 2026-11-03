package com.puzzlerealm.backend.auth.repository;
import com.puzzlerealm.backend.auth.entity.PlayerProfile; import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface PlayerProfileRepository extends JpaRepository<PlayerProfile,UUID>{ Optional<PlayerProfile> findByUserId(UUID userId); Optional<PlayerProfile> findByUserUsername(String username); }
