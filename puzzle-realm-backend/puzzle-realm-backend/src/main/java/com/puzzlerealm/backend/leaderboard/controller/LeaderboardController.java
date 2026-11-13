package com.puzzlerealm.backend.leaderboard.controller;

import com.puzzlerealm.backend.leaderboard.domain.LeaderboardGame;
import com.puzzlerealm.backend.leaderboard.domain.LeaderboardRange;
import com.puzzlerealm.backend.leaderboard.dto.LeaderboardResponse;
import com.puzzlerealm.backend.leaderboard.service.LeaderboardService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Locale;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Leaderboard", description = "Public rankings built asynchronously from domain events; the caller's position comes from the session.")
@SecurityRequirement(name = "sessionCookie")
@RestController
@RequestMapping("/api/v1/leaderboard")
public class LeaderboardController {
    private final LeaderboardService service;

    public LeaderboardController(LeaderboardService service) {
        this.service = service;
    }

    /** game: OVERALL | CODEBREAK | WORD_SCRAMBLE | OCEAN_QUEST; range: DAILY | WEEKLY | MONTHLY | ALL_TIME. */
    @GetMapping
    public LeaderboardResponse leaderboard(@RequestParam(defaultValue = "OVERALL") String game,
            @RequestParam(defaultValue = "ALL_TIME") String range,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        String g = game.toUpperCase(Locale.ROOT);
        LeaderboardGame selected = "OVERALL".equals(g) ? null : LeaderboardGame.valueOf(g);
        return service.leaderboard(selected, LeaderboardRange.valueOf(range.toUpperCase(Locale.ROOT)), page,
                size);
    }
}
