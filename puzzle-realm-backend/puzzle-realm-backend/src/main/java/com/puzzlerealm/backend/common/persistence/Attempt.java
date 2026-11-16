package com.puzzlerealm.backend.common.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * One submitted answer, for any game. Codebreak and Word Scramble attempts belong to a round ({@code round_id});
 * Fish Rescue and Ocean Quest attempts belong to a challenge ({@code challenge_id}); the {@code kind} discriminator
 * fixes which, and the table CHECK enforces it. Each game keeps its own typed subclass and repository, so the
 * persistence layout is shared but module code stays game-specific.
 *
 * <p>
 * {@code detail} is the game-specific payload (a guess and its feedback, a submitted word, a fish count). It is only
 * ever read together with its row and never filtered on; everything queried is a real column.
 */
@Entity
@Table(name = "attempts")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "kind", length = 16)
public abstract class Attempt {
    @Id
    protected UUID id;
    @Column(name = "round_id", updatable = false)
    protected UUID roundId;
    @Column(name = "challenge_id", updatable = false)
    protected UUID challengeId;
    @Column(name = "request_id", nullable = false, updatable = false)
    protected UUID requestId;
    @Column(name = "attempt_number", nullable = false, updatable = false)
    protected int attemptNumber;
    @Column(nullable = false, updatable = false)
    protected boolean correct;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false, columnDefinition = "jsonb")
    protected Map<String, Object> detail;
    @Column(name = "created_at", nullable = false, updatable = false)
    protected Instant createdAt;

    protected Attempt() {
    }

    protected Attempt(UUID roundId, UUID challengeId, UUID requestId, int attemptNumber, boolean correct,
            Map<String, Object> detail, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.roundId = roundId;
        this.challengeId = challengeId;
        this.requestId = requestId;
        this.attemptNumber = attemptNumber;
        this.correct = correct;
        this.detail = detail;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public int getAttemptNumber() {
        return attemptNumber;
    }

    public boolean isCorrect() {
        return correct;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    protected String text(String key) {
        Object value = detail.get(key);
        return value == null ? null : value.toString();
    }

    protected int number(String key) {
        return ((Number) detail.get(key)).intValue();
    }
}
