package com.puzzlerealm.backend.event.outbox;

import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface DomainEventOutboxRepository extends JpaRepository<DomainEventOutbox, UUID> {
  @Query("select cast(e.status as string), count(e) from DomainEventOutbox e group by e.status")
  List<Object[]> countGroupedByStatus();

  @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @Query(
      "select e from DomainEventOutbox e where e.status='PENDING' and e.nextAttemptAt<=:now order"
          + " by e.createdAt")
  List<DomainEventOutbox> findClaimableForUpdate(
      @Param("now") Instant now, org.springframework.data.domain.Pageable page);
}
