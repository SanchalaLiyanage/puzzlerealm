package com.puzzlerealm.backend.codebreak.domain;

public record CodebreakScore(int baseScore, int attemptBonus, int timeBonus) {
    public int total() {
        return baseScore + attemptBonus + timeBonus;
    }
}
