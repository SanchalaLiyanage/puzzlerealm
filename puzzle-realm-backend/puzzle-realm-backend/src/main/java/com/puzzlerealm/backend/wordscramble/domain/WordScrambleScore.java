package com.puzzlerealm.backend.wordscramble.domain;

public record WordScrambleScore(int baseScore, int attemptBonus, int timeBonus) {
    public int total() {
        return baseScore + attemptBonus + timeBonus;
    }
}
