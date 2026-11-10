package com.puzzlerealm.backend.codebreak.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "codebreak_puzzles")
public class CodebreakPuzzle {

    @Id
    private UUID id;

    @Column(name = "game_round_id", nullable = false, unique = true)
    private UUID gameRoundId;

    @Column(name = "secret_code", nullable = false)
    private String secretCode;

    @Column(nullable = false)
    private int codeLength;

    @Column(nullable = false)
    private Instant createdAt;

    protected CodebreakPuzzle() {
    }

    public CodebreakPuzzle(UUID round, String secret, Instant now) {
        id = UUID.randomUUID();
        gameRoundId = round;
        secretCode = secret;
        codeLength = secret.length();
        createdAt = now;
    }

    public String getSecretCode() {
        return secretCode;
    }

    public int getCodeLength() {
        return codeLength;
    }
}
