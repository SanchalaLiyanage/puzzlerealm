package com.puzzlerealm.backend.event.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DomainEventDispatcher {
    private static final Logger log = LoggerFactory.getLogger(DomainEventDispatcher.class);
    private final DomainEventOutboxService outbox;
    private final ApplicationEventPublisher publisher;

    public DomainEventDispatcher(DomainEventOutboxService o, ApplicationEventPublisher p) {
        outbox = o;
        publisher = p;
    }

    @Scheduled(fixedDelayString = "${app.outbox.fixed-delay:PT5S}")
    public void dispatch() {
        for (var event : outbox.claim(20)) {
            long started = System.nanoTime();
            try {
                publisher.publishEvent(
                        new DispatchedDomainEvent(event.getId(), event.getEventType(), event.getPayload()));
                outbox.completed(event.getId());
                log.info("outbox eventId={} type={} result=completed durationMs={}", event.getId(),
                        event.getEventType(), (System.nanoTime() - started) / 1_000_000);
            } catch (Exception ex) {
                outbox.failed(event.getId(), ex);
                log.warn("outbox eventId={} type={} result=retry", event.getId(), event.getEventType(), ex);
            }
        }
    }

    public record DispatchedDomainEvent(java.util.UUID eventId, String eventType, String payload) {
    }
}
