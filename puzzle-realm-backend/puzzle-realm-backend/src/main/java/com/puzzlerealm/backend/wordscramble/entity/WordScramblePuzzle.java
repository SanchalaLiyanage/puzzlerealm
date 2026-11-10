package com.puzzlerealm.backend.wordscramble.entity;

import com.puzzlerealm.backend.game.domain.Difficulty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "word_scramble_puzzles")
public class WordScramblePuzzle {
    @Id
    private UUID id;

    @Column(name = "game_round_id", nullable = false, unique = true)
    private UUID gameRoundId;

    @Column(nullable = false)
    private String answer;

    @Column(name = "scrambled_letters", nullable = false)
    private String scrambledLetters;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;

    @Column(nullable = false)
    private Instant createdAt;

    protected WordScramblePuzzle() {
    }

    public WordScramblePuzzle(UUID roundId, String answer, String scrambled, Difficulty difficulty, Instant createdAt) {
        id = UUID.randomUUID();
        gameRoundId = roundId;
        this.answer = answer;
        scrambledLetters = scrambled;
        this.difficulty = difficulty;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getGameRoundId() {
        return gameRoundId;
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
