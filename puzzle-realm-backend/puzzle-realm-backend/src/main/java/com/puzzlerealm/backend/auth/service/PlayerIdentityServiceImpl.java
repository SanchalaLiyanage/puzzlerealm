package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.dto.*;
import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerIdentityServiceImpl implements PlayerIdentityService {
  private final PlayerProfileRepository profiles;
  private final CurrentUserProvider current;
  private final Clock clock;

  public PlayerIdentityServiceImpl(
      PlayerProfileRepository profiles, CurrentUserProvider current, Clock clock) {
    this.profiles = profiles;
    this.current = current;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public PlayerIdentityResponse me() {
    return response(find(current.userId()));
  }

  @Transactional
  public PlayerIdentityResponse update(UpdatePlayerProfileRequest r) {
    PlayerProfile p = find(current.userId());
    p.updateIdentity(r.displayName().trim(), r.avatarKey(), clock.instant());
    return response(p);
  }

  @Transactional(readOnly = true)
  public PlayerIdentityResponse publicProfile(String username) {
    return response(
        profiles
            .findByUserUsername(username.toLowerCase(java.util.Locale.ROOT))
            .orElseThrow(() -> new ResourceNotFoundException("Player was not found")));
  }

  private PlayerProfile find(java.util.UUID id) {
    return profiles
        .findByUserId(id)
        .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"));
  }

  private PlayerIdentityResponse response(PlayerProfile p) {
    return toResponse(p);
  }

  /**
   * Shared with the avatar service. The picture URL carries the upload time as a cache-busting
   * version.
   */
  static PlayerIdentityResponse toResponse(PlayerProfile p) {
    String url =
        p.getAvatarUpdatedAt() == null
            ? null
            : "/api/v1/players/"
                + p.getUser().getUsername()
                + "/avatar?v="
                + p.getAvatarUpdatedAt().toEpochMilli();
    return new PlayerIdentityResponse(
        p.getId(),
        p.getUser().getUsername(),
        p.getDisplayName(),
        p.getAvatarKey(),
        p.getLevel(),
        p.getExperiencePoints(),
        url);
  }
}
