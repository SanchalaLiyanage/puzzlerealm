package com.puzzlerealm.backend.fishrescue.controller;

import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.*;
import com.puzzlerealm.backend.fishrescue.service.FishRescueChallengeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Fish Rescue", description = "Authenticated recovery challenges. Provider answers, expected fish/chest counts, and reservation details are not public API data.")
@SecurityRequirement(name = "sessionCookie")
@RestController
@RequestMapping("/api/v1/fish-rescue/challenges")
public class FishRescueController {
    private final FishRescueChallengeService service;

    public FishRescueController(FishRescueChallengeService s) {
        service = s;
    }

    @Operation(summary = "Create a recovery challenge")
    @PostMapping
    public Challenge start(@Valid @RequestBody Start r) {
        return service.start(r);
    }

    @GetMapping("/{id}")
    public Challenge get(@PathVariable UUID id) {
        return service.get(id);
    }

    @Operation(summary = "Submit an idempotent fish-count answer")
    @PostMapping("/{id}/answers")
    public Result answer(@PathVariable UUID id, @Valid @RequestBody Answer r) {
        return service.answer(id, r);
    }

    @GetMapping("/{id}/result")
    public Result result(@PathVariable UUID id) {
        return service.result(id);
    }
}
