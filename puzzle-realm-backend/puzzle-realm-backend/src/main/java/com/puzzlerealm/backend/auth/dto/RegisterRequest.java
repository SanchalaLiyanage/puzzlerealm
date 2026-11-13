package com.puzzlerealm.backend.auth.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(@NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_]{3,32}") String username,
        @NotBlank @Size(min = 12, max = 72) String password) {
}
