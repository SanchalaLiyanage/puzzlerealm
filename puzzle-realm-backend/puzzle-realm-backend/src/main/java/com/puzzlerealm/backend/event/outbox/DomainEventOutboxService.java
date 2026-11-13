package com.puzzlerealm.backend.event.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DomainEventOutboxService {
    private final DomainEventOutboxRepository events;
    private final ObjectMapper json;
    private final Clock clock;

    public DomainEventOutboxService(DomainEventOutboxRepository events, ObjectMapper json, Clock clock) {
        this.events = events;
        this.json = json;
        this.clock = clock;
    }

    @Transactional
    public void record(String type, String aggregateType, UUID aggregateId, Object payload) {
        try {
            events.save(new DomainEventOutbox(type, aggregateType, aggregateId,
                    json.writeValueAsString(payload), clock.instant()));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to serialize domain event", ex);
        }
    }

    @Transactional
    public java.util.List<DomainEventOutbox> claim(int batchSize) {
        var claimed = events.findClaimableForUpdate(clock.instant(),
                org.springframework.data.domain.PageRequest.of(0, batchSize));
        claimed.forEach(e -> e.claim(clock.instant()));
        return java.util.List.copyOf(claimed);
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Long> countByStatus() {
        var result = new java.util.LinkedHashMap<String, Long>();
        for (OutboxStatus s : OutboxStatus.values())
            result.put(s.name(), 0L);
        for (Object[] row : events.countGroupedByStatus())
            result.put((String) row[0], ((Number) row[1]).longValue());
        return result;
    }

    @Transactional
    public void completed(UUID id) {
        events.findById(id).ifPresent(e -> e.complete(clock.instant()));
    }

    @Transactional
    public void failed(UUID id, Exception cause) {
        events.findById(id).ifPresent(e -> {
            int shift = Math.min(e.getAttempts(), 6);
            e.retry(clock.instant().plusSeconds(1L << shift), sanitize(cause));
        });
    }

    private String sanitize(Exception e) {
        String m = e.getMessage();
        return (m == null ? e.getClass().getSimpleName() : m).replaceAll("[\\r\\n]", " ").substring(0,
                Math.min(512, m == null ? e.getClass().getSimpleName().length() : m.length()));
    }
}
