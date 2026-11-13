package com.puzzlerealm.backend.wordscramble.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

public record WordScrambleSubmission(@NotNull UUID requestId, @NotBlank @Size(max = 128) String answer) {
}
