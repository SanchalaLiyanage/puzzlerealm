package com.puzzlerealm.backend.rewards.controller;

import com.puzzlerealm.backend.rewards.dto.RewardsDtos.RedeemRequest;
import com.puzzlerealm.backend.rewards.dto.RewardsDtos.RewardsOverview;
import com.puzzlerealm.backend.rewards.service.RewardsService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Rewards", description = "Reward store, inventory and achievements of the signed-in player. Points are credited asynchronously from domain events.")
@SecurityRequirement(name = "sessionCookie")
@RestController
@RequestMapping("/api/v1/rewards")
public class RewardsController {
    private final RewardsService service;

    public RewardsController(RewardsService service) {
        this.service = service;
    }

    @GetMapping
    public RewardsOverview overview() {
        return service.overview();
    }

    /** 409 when the balance is too low or a one-per-player reward is already owned; 400 for an unknown reward code. */
    @PostMapping("/redemptions")
    public RewardsOverview redeem(@Valid @RequestBody RedeemRequest request) {
        return service.redeem(request.rewardCode());
    }
}
