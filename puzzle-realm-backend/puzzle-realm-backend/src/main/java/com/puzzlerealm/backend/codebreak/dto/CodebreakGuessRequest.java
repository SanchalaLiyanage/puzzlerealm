package com.puzzlerealm.backend.codebreak.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CodebreakGuessRequest(@NotNull UUID requestId, @NotBlank @Size(max = 16) String guess) {
}
