package com.puzzlerealm.backend.settings.repository;

import com.puzzlerealm.backend.settings.entity.PlayerSettings;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerSettingsRepository extends JpaRepository<PlayerSettings, UUID> { }
