# Event-driven architecture

State changes are announced as **domain events**. Producers do not know who consumes them.

```mermaid
sequenceDiagram
  participant S as Game / auth / rewards service
  participant R as OutboxEventRecorder
  participant DB as domain_event_outbox
  participant D as DomainEventDispatcher (scheduled)
  participant P as Projectors
  S->>S: change state (one DB transaction)
  S->>R: publishEvent(RoundSolvedEvent)
  R->>DB: INSERT outbox row (same transaction)
  Note over S,DB: commit: state change and event exist together or not at all
  D->>DB: claim up to 20 PENDING rows (pessimistic lock)
  D->>P: publish DispatchedDomainEvent
  P->>P: processed_domain_events check, then update read model (one transaction)
  D->>DB: mark COMPLETED (or retry with exponential backoff)
```

## Event inventory

| Group | Events |
| --- | --- |
| Game lifecycle | `GAME_STARTED`, `ROUND_ACTIVATED`, `ROUND_SOLVED`, `ROUND_EXPIRED`, `ROUND_FAILED`, `LIFE_LOST`, `RECOVERY_OFFERED`, `RECOVERY_GRANTED`, `WORD_SCRAMBLE_ANSWER_SUBMITTED` |
| Ocean Quest | challenge solved/failed/timed out, mission completed, achievement unlocked |
| Rewards / settings | reward redeemed, achievement unlocked, settings updated, password changed |
| Virtual identity | `USER_REGISTERED`, `USER_LOGGED_IN`, `ACCOUNT_LOCKED` (carry ids only, never credentials) |

Stable names live in `EventTypes`; consumers match on those strings, not Java class names.

## Guarantees

* **Atomic publish (transactional outbox).** The outbox row is written in the same transaction as the state change, so an event cannot be lost or invented.
* **At-least-once delivery.** `DomainEventDispatcher` claims rows, publishes, then marks them `COMPLETED`; failures are retried with exponential backoff and an attempt counter.
* **Idempotent consumers.** `LeaderboardProjector` and `PlayerStatisticsProjector` check the `processed_domain_events` ledger, and the leaderboard also has a unique `event_id`. The ledger insert and the read-model update commit together, so a redelivered event is a no-op, not a double count.
* **Typed audit trail.** `LifecycleAuditListener` has one `@TransactionalEventListener(AFTER_COMMIT)` handler per event type, so rolled-back changes are never logged.
* **Observability.** `GET /api/v1/admin/event-pipeline` (ADMIN only) shows outbox rows per delivery status.

## Limits and alternatives

Delivery is **in-process**: the dispatcher publishes to Spring listeners in the same JVM. A message broker (Kafka, RabbitMQ) would add independent consumer deployment and cross-service delivery. The outbox is already the correct first half of that design: only the dispatcher's publish step would change to send to the broker. Direct service calls were rejected because they couple the game code to every consumer.

On the front end, user interaction is event-driven too (click and submit handlers), and TanStack Query reacts to server responses by updating cached state.
