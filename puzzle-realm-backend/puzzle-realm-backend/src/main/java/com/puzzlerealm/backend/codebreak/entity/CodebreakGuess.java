package com.puzzlerealm.backend.codebreak.entity;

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
@Table(
        name = "codebreak_guesses",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "uk_codebreak_guesses_round_request",
                    columnNames = {"round_id", "request_id"}),
            @UniqueConstraint(
                    name = "uk_codebreak_guesses_round_attempt",
                    columnNames = {"round_id", "attempt_number"})
        })
public class CodebreakGuess {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "round_id", nullable = false)
    private GameRound round;

    @Column(name = "request_id", nullable = false)
    private UUID requestId;

    @Column(name = "guess_value", nullable = false, length = 10)
    private String guessValue;

    @Column(nullable = false)
    private int exactMatches;

    @Column(nullable = false)
    private int misplacedMatches;

    @Column(nullable = false)
    private int attemptNumber;

    @Column(nullable = false)
    private Instant createdAt;

    protected CodebreakGuess() {
    }

    public CodebreakGuess(
            GameRound round,
            UUID requestId,
            String guessValue,
            int exactMatches,
            int misplacedMatches,
            int attemptNumber,
            Instant createdAt) {
        id = UUID.randomUUID();
        this.round = round;
        this.requestId = requestId;
        this.guessValue = guessValue;
        this.exactMatches = exactMatches;
        this.misplacedMatches = misplacedMatches;
        this.attemptNumber = attemptNumber;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public String getGuessValue() {
        return guessValue;
    }

    public int getExactMatches() {
        return exactMatches;
    }

    public int getMisplacedMatches() {
        return misplacedMatches;
    }

    public int getAttemptNumber() {
        return attemptNumber;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
