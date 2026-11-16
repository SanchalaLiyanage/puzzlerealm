package com.puzzlerealm.backend.wordscramble.domain;

import com.puzzlerealm.backend.game.domain.Difficulty;
import java.time.Instant;

/**
 * A round's word and its scramble. Persisted as the round's puzzle document ({@code game_rounds.puzzle}); only the
 * scrambled letters ever reach the client until the round is over.
 */
public class WordScrambleRoundPuzzle {
    private final String answer;
    private final String scrambledLetters;
    private final Difficulty difficulty;
    private final Instant createdAt;

    public WordScrambleRoundPuzzle(String answer, String scrambledLetters, Difficulty difficulty,
            Instant createdAt) {
        this.answer = answer;
        this.scrambledLetters = scrambledLetters;
        this.difficulty = difficulty;
        this.createdAt = createdAt;
    }

    public String getAnswer() {
        return answer;
    }

    public String getScrambledLetters() {
        return scrambledLetters;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
