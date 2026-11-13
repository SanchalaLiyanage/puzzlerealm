package com.puzzlerealm.backend.statistics.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

/** Ledger row proving that {@code consumer} already applied {@code eventId}; the unique key is the idempotency guard. */
@Entity
@Table(name = "processed_domain_events", uniqueConstraints = @UniqueConstraint(name = "uk_processed_domain_event", columnNames = {
        "consumer", "event_id" }))
public class ProcessedDomainEvent {
    @Id
    private UUID id;
    @Column(nullable = false, length = 100)
    private String consumer;
    @Column(name = "event_id", nullable = false)
    private UUID eventId;
    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected ProcessedDomainEvent() {
    }

    public ProcessedDomainEvent(String consumer, UUID eventId, Instant now) {
        this.id = UUID.randomUUID();
        this.consumer = consumer;
        this.eventId = eventId;
        this.processedAt = now;
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getConsumer() {
        return consumer;
    }
}
