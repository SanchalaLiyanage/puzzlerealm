package com.puzzlerealm.backend.wordscramble.domain;

import com.puzzlerealm.backend.game.domain.Difficulty;

public record WordScramblePuzzle(String answer, String scrambledLetters, Difficulty difficulty) {
}
