# Event-driven architecture

Implemented domain event models include `GameStartedEvent`, `RoundSolvedEvent`, `RoundExpiredEvent`, `RoundFailedEvent`, `LifeLostEvent`, `RecoveryOfferedEvent`, and `RecoveryGrantedEvent`. Listeners log lifecycle/audit data after transaction commit. A `DomainEventOutbox` persists selected events with status, retry time, attempt count, and a pessimistic claim query.

```mermaid
sequenceDiagram
  participant G as Game service
  participant T as Transaction
  participant O as DomainEventOutbox
  participant L as Audit listener
  G->>T: change session/round state
  G->>O: persist selected outbox event
  G->>L: publish application event
  T-->>L: AFTER_COMMIT audit callback
```

Important limitation: persistence of an outbox record is implemented, but this evidence does not establish an external dispatcher, downstream consumer idempotency, or reliable delivery. Application events alone must not be interpreted as guaranteed distributed delivery.
