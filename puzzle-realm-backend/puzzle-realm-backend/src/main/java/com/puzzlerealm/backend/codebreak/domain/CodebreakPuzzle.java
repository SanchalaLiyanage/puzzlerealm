package com.puzzlerealm.backend.codebreak.domain;

import java.time.Instant;

/**
 * A round's secret code. Persisted as the round's puzzle document ({@code game_rounds.puzzle}); never sent to the client.
 */
public class CodebreakPuzzle {
    private final String secretCode;
    private final int codeLength;
    private final Instant createdAt;

    public CodebreakPuzzle(String secretCode, Instant createdAt) {
        this(secretCode, secretCode.length(), createdAt);
    }

    public CodebreakPuzzle(String secretCode, int codeLength, Instant createdAt) {
        this.secretCode = secretCode;
        this.codeLength = codeLength;
        this.createdAt = createdAt;
    }

    public String getSecretCode() {
        return secretCode;
    }

    public int getCodeLength() {
        return codeLength;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
