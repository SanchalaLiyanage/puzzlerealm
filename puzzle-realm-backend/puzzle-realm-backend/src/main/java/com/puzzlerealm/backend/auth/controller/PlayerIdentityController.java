package com.puzzlerealm.backend.auth.controller;

import com.puzzlerealm.backend.auth.api.PlayerIdentityApi;
import com.puzzlerealm.backend.auth.dto.*;
import com.puzzlerealm.backend.auth.service.PlayerIdentityService;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PlayerIdentityController implements PlayerIdentityApi {
    private final PlayerIdentityService service;

    public PlayerIdentityController(PlayerIdentityService service) {
        this.service = service;
    }

    public PlayerIdentityResponse me() {
        return service.me();
    }

    public PlayerIdentityResponse update(UpdatePlayerProfileRequest r) {
        return service.update(r);
    }

    public PlayerIdentityResponse publicProfile(String u) {
        return service.publicProfile(u);
    }
}
