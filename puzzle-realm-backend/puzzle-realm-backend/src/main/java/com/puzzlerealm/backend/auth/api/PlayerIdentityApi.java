package com.puzzlerealm.backend.auth.api;

import com.puzzlerealm.backend.auth.dto.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(
    name = "Player identity",
    description =
        "Virtual player identity. Updates always apply to the authenticated player's profile.")
@SecurityRequirement(name = "sessionCookie")
@RequestMapping("/api/v1/players")
public interface PlayerIdentityApi {
  @GetMapping("/me")
  PlayerIdentityResponse me();

  @PatchMapping("/me")
  PlayerIdentityResponse update(@Valid @RequestBody UpdatePlayerProfileRequest request);

  @GetMapping("/{username}")
  PlayerIdentityResponse publicProfile(@PathVariable String username);
}
