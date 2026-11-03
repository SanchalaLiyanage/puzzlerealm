package com.puzzlerealm.backend.auth.dto;
import java.util.UUID;
public record PlayerIdentityResponse(UUID playerId,String username,String displayName,String avatarKey,int level,long experiencePoints) { }
