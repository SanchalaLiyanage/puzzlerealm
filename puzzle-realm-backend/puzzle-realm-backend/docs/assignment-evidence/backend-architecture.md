# Backend architecture

Puzzle Realm is a Spring Boot modular monolith. The React client is planned only; it is not part of this repository.

```mermaid
flowchart LR
  Client[Planned React client] -->|HTTPS REST, session cookie + CSRF header| Controllers
  Controllers[REST controllers] --> Security[Spring Security / CurrentUserProvider]
  Controllers --> Games[Game, CODEBREAK and Word Scramble services]
  Controllers --> Rescue[Fish Rescue services]
  Games --> Events[Application events + transactional outbox]
  Rescue --> Fish[External Fish Game API]
  Games --> DB[(PostgreSQL / Flyway)]
  Rescue --> DB
  Events --> DB
```

Authentication creates a server-side session. Services resolve the authenticated `User` to a `PlayerProfile`; game ownership queries use the profile identifier. Flyway owns schema evolution while JPA validates mappings.

The Fish Rescue flow deliberately separates reservation, provider call, and finalization. The HTTP request is outside the database transaction; reservation and finalization use short owner-scoped transactions.
