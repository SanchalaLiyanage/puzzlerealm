package com.puzzlerealm.backend.statistics.controller;

import com.puzzlerealm.backend.statistics.dto.PlayerStatisticsResponse;
import com.puzzlerealm.backend.statistics.service.PlayerStatisticsService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Player statistics", description = "Read model of the signed-in player's results, built asynchronously from domain events.")
@SecurityRequirement(name = "sessionCookie")
@RestController
@RequestMapping("/api/v1/players/me/statistics")
public class PlayerStatisticsController {
    private final PlayerStatisticsService service;

    public PlayerStatisticsController(PlayerStatisticsService service) {
        this.service = service;
    }

    @GetMapping
    public PlayerStatisticsResponse mine() {
        return service.mine();
    }
}
