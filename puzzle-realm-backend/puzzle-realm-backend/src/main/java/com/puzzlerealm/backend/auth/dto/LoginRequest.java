package com.puzzlerealm.backend.auth.dto;

import jakarta.validation.constraints.*;

public record LoginRequest(@NotBlank @Size(max = 254) String identifier,
        @NotBlank @Size(max = 72) String password) {
}
