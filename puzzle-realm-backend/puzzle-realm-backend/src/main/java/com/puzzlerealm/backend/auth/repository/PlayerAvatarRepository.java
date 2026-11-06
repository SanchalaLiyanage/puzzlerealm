package com.puzzlerealm.backend.auth.repository;

import com.puzzlerealm.backend.auth.entity.PlayerAvatar;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerAvatarRepository extends JpaRepository<PlayerAvatar, UUID> { }
