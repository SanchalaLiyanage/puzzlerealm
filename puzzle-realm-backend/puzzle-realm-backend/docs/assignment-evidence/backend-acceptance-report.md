# Backend acceptance report

Updated 2026-11-06. Evidence is in [testing-evidence.md](testing-evidence.md).

## Readiness: READY FOR REVIEW, with two items to re-run

* Compilation and 179 of 184 unit/web tests pass; 0 assertion failures.
* **Re-run required (environment limits, not defects found):** the 5 `FishGameApiClientTest` cases need loopback sockets, and the PostgreSQL integration tests and application smoke test need Docker (`mvn clean verify`).

## Feature matrix

| Capability | Implemented | Verified by |
| --- | --- | --- |
| Authentication, sessions, CSRF, BCrypt | Yes | `AuthServiceImplTest`, `GameSessionTimeoutSecurityTest` |
| Account lockout and generic failure answers | Yes | `UserLockoutTest`, `AuthServiceImplTest` |
| Role-based authorisation (ADMIN) | Yes | `AdminSecurityTest` |
| CODEBREAK, Word Scramble, Ocean Quest lifecycles | Yes | Unit tests, `*IT` (Docker) |
| Fish Rescue reservation and finalisation | Yes | `FishRescue*Test` |
| Fish Game API client (retry, circuit breaker, validation) | Yes | `FishGameApiClientTest` (needs loopback) |
| Transactional outbox, dispatcher, idempotent projectors | Yes | `OutboxEventRecorderTest`, `*ProjectorTest`, `*FlowIT` (Docker) |
| Module boundaries (no cycle, thin controllers) | Yes | `ModuleBoundaryTest` |
| Flyway / PostgreSQL persistence (V1 to V24) | Yes | `PostgresFlywayIT` (Docker) |
| OpenAPI / Swagger | Yes | Annotated on every controller; disabled in production |
| Container and CI | Yes | Dockerfile, `verify.yml` (not executed here) |

## Endpoint inventory

| Area | Routes |
| --- | --- |
| Authentication | `GET /api/v1/auth/csrf`, `POST /register`, `POST /login`, `GET /me`, `POST /logout` |
| Player identity | `GET /api/v1/players/me`, `PATCH /me`, `GET /{username}`; profile picture: `PUT`/`DELETE /me/avatar`, `GET /{username}/avatar` |
| Sessions | `POST /api/v1/game-sessions`, `GET /active`, `GET /{id}`, `GET /{id}/round`, `POST /{id}/round/timeout`, `POST /{id}/abandon` |
| CODEBREAK / Word Scramble | `.../sessions/{id}/round`, `/guesses` or `/answers`, history |
| Fish Rescue | `POST /api/v1/fish-rescue/challenges`, `GET /{id}`, `POST /{id}/answers`, `GET /{id}/result` |
| Administration | `GET /api/v1/admin/event-pipeline` (ADMIN only) |

## Remaining risks

* Rate limiting is per instance and in memory; use a shared store when scaling out.
* Delivery of events is in-process (no external broker).
* Production needs `SESSION_COOKIE_SECURE=true`, a trusted `FRONTEND_ORIGIN`, `FORWARD_HEADERS_STRATEGY` behind a proxy, and real database secrets.
* The hand-written circuit breaker is per instance.
