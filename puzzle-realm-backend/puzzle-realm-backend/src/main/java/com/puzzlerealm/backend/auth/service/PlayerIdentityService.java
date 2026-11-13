package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.dto.*;

public interface PlayerIdentityService {
    PlayerIdentityResponse me();

    PlayerIdentityResponse update(UpdatePlayerProfileRequest request);

    PlayerIdentityResponse publicProfile(String username);
}
