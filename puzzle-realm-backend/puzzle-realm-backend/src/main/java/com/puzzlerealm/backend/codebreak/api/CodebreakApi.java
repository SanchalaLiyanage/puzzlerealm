package com.puzzlerealm.backend.codebreak.api;

import com.puzzlerealm.backend.codebreak.dto.*;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RequestMapping("/api/v1/codebreak/sessions")
@Tag(name = "CODEBREAK", description = "Authenticated CODEBREAK round retrieval and idempotent guesses. Responses never contain the secret code.")
@SecurityRequirement(name = "sessionCookie")
public interface CodebreakApi {
    @GetMapping("/{sessionId}/round")
    CodebreakRoundResponse round(@PathVariable UUID sessionId);

    @PostMapping("/{sessionId}/guesses")
    CodebreakGuessResponse submit(@PathVariable UUID sessionId,
            @Valid @RequestBody CodebreakGuessRequest request);

    @GetMapping("/{sessionId}/guesses")
    List<CodebreakGuessResponse> history(@PathVariable UUID sessionId);
}
