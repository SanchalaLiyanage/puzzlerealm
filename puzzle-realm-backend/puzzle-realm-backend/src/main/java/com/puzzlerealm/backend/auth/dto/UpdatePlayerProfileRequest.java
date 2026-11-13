package com.puzzlerealm.backend.auth.dto;

import jakarta.validation.constraints.*;

public record UpdatePlayerProfileRequest(@NotBlank @Size(min = 3, max = 32) String displayName,
        @NotBlank @Pattern(regexp = "default|coral|ocean|star") String avatarKey) {
}
