package com.puzzlerealm.backend.wordscramble.entity;

import com.puzzlerealm.backend.game.entity.GameRound;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "word_scramble_attempts", uniqueConstraints = {
        @UniqueConstraint(name = "uk_word_scramble_attempt_round_request", columnNames = {"round_id", "request_id"}),
        @UniqueConstraint(name = "uk_word_scramble_attempt_round_number", columnNames = {"round_id", "attempt_number"})
})
public class WordScrambleAttempt {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "round_id", nullable = false)
    private GameRound round;

    @Column(name = "request_id", nullable = false)
    private UUID requestId;

    @Column(name = "submitted_answer", nullable = false)
    private String submittedAnswer;

    @Column(nullable = false)
    private boolean correct;

    @Column(nullable = false)
    private int attemptNumber;

    @Column(nullable = false)
    private Instant createdAt;

    protected WordScrambleAttempt() {
    }

    public WordScrambleAttempt(GameRound round, UUID requestId, String answer, boolean correct, int number, Instant at) {
        id = UUID.randomUUID();
        this.round = round;
        this.requestId = requestId;
        submittedAnswer = answer;
        this.correct = correct;
        attemptNumber = number;
        createdAt = at;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public String getSubmittedAnswer() {
        return submittedAnswer;
    }

    public boolean isCorrect() {
        return correct;
    }

    public int getAttemptNumber() {
        return attemptNumber;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
