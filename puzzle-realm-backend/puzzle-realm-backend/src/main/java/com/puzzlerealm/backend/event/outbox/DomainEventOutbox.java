package com.puzzlerealm.backend.event.outbox;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "domain_event_outbox")
public class DomainEventOutbox {
    @Id
    private UUID id;
    @Column(name = "event_type", nullable = false)
    private String eventType;
    @Column(name = "aggregate_type", nullable = false)
    private String aggregateType;
    @Column(name = "aggregate_id", nullable = false)
    private UUID aggregateId;
    @Column(nullable = false, length = 10000)
    private String payload;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutboxStatus status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "processed_at")
    private Instant processedAt;
    @Column(nullable = false)
    private int attempts;
    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;
    @Column(name = "last_error", length = 512)
    private String lastError;
    @Column(name = "locked_at")
    private Instant lockedAt;

    protected DomainEventOutbox() {
    }

    public DomainEventOutbox(String type, String aggregateType, UUID aggregateId, String payload,
            Instant now) {
        id = UUID.randomUUID();
        eventType = type;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.payload = payload;
        status = OutboxStatus.PENDING;
        createdAt = now;
        nextAttemptAt = now;
    }

    public void claim(Instant now) {
        if (status != OutboxStatus.PENDING)
            throw new IllegalStateException("Outbox event is not pending");
        status = OutboxStatus.PROCESSING;
        lockedAt = now;
        attempts++;
    }

    public void complete(Instant now) {
        status = OutboxStatus.COMPLETED;
        processedAt = now;
        lockedAt = null;
    }

    public void retry(Instant next, String error) {
        status = OutboxStatus.PENDING;
        nextAttemptAt = next;
        lastError = error;
        lockedAt = null;
    }

    public UUID getId() {
        return id;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public int getAttempts() {
        return attempts;
    }
}
