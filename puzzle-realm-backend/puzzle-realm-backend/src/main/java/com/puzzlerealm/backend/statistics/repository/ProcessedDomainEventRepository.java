package com.puzzlerealm.backend.statistics.repository;

import com.puzzlerealm.backend.statistics.entity.ProcessedDomainEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedDomainEventRepository extends JpaRepository<ProcessedDomainEvent, UUID> {
    boolean existsByConsumerAndEventId(String consumer, UUID eventId);
}
