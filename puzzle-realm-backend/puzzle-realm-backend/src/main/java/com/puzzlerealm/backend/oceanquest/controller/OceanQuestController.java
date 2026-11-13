package com.puzzlerealm.backend.oceanquest.controller;

import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.HistoryEntry;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.LeaderboardEntry;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.MissionSummary;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.RunResponse;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.StatsResponse;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.SubmitRequest;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.SubmitResponse;
import com.puzzlerealm.backend.oceanquest.service.OceanQuestQueryService;
import com.puzzlerealm.backend.oceanquest.service.OceanQuestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Ocean Quest", description = "Authenticated fish-counting missions backed by the external Fish API. Expected counts are revealed only after a challenge closes.")
@SecurityRequirement(name = "sessionCookie")
@RestController
@RequestMapping("/api/v1/ocean-quest")
public class OceanQuestController {
    private final OceanQuestService service;
    private final OceanQuestQueryService queries;

    public OceanQuestController(OceanQuestService service, OceanQuestQueryService queries) {
        this.service = service;
        this.queries = queries;
    }

    @GetMapping("/missions")
    public List<MissionSummary> missions() {
        return queries.missions();
    }

    @Operation(summary = "Start a mission, or resume the active run of it")
    @PostMapping("/missions/{code}/runs")
    public RunResponse start(@PathVariable String code) {
        return service.start(code);
    }

    @Operation(summary = "Current state of a run; used to recover after a browser refresh")
    @GetMapping("/runs/{runId}")
    public RunResponse run(@PathVariable UUID runId) {
        return service.get(runId);
    }

    @Operation(summary = "Ensure the run has a current challenge, retrieving a new Fish API picture when needed")
    @PostMapping("/runs/{runId}/challenge")
    public RunResponse challenge(@PathVariable UUID runId) {
        return service.ensureChallenge(runId);
    }

    @Operation(summary = "Submit an idempotent fish-count answer")
    @PostMapping("/runs/{runId}/challenges/{challengeId}/answers")
    public SubmitResponse answer(@PathVariable UUID runId, @PathVariable UUID challengeId,
            @Valid @RequestBody SubmitRequest request) {
        return service.submit(runId, challengeId, request);
    }

    @PostMapping("/runs/{runId}/abandon")
    public RunResponse abandon(@PathVariable UUID runId) {
        return service.abandon(runId);
    }

    @GetMapping("/runs")
    public List<HistoryEntry> history(@RequestParam(defaultValue = "10") int limit) {
        return queries.history(limit);
    }

    @GetMapping("/stats")
    public StatsResponse stats() {
        return queries.stats();
    }

    @GetMapping("/leaderboard")
    public List<LeaderboardEntry> leaderboard(@RequestParam(defaultValue = "CORAL_FRONTIER") String mission) {
        return queries.leaderboard(mission);
    }
}
