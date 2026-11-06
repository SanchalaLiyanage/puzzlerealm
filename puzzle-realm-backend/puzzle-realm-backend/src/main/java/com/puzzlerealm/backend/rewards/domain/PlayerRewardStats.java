package com.puzzlerealm.backend.rewards.domain;

/** The facts achievements are measured against, derived from the ledger and redemptions. */
public record PlayerRewardStats(long lifetimePoints, long winCount, long oceanQuestWins, long redemptions) { }
