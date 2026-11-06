# Puzzle Realm backend

Java 21 / Spring Boot 3.5 backend for CODEBREAK, Word Scramble, and Fish Rescue. It uses PostgreSQL, Flyway, server-side sessions, and an outbox for lifecycle events.

## Architecture

- A server-side `JSESSIONID` authenticates private API requests; services derive the player identity from it.
- Game services manage rounds, deadlines, attempts, scores, and recovery eligibility transactionally.
- Fish Rescue reserves state, calls its external provider outside a transaction, then finalizes atomically. Expected answers and reservation tokens are never exposed.
- Flyway manages the schema; Hibernate only validates it in production.

## Prerequisites

- JDK 21
- Maven 3.9+
- PostgreSQL 16+ for runtime and integration tests

## Configuration

| Variable | Development default | Production |
| --- | --- | --- |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/puzzlerealm` | Required |
| `DATABASE_USERNAME` | `puzzlerealm` | Required |
| `DATABASE_PASSWORD` | `puzzlerealm` | Required |
| `FRONTEND_ORIGIN` | `http://localhost:5173` | Trusted origin only |
| `SESSION_COOKIE_SECURE` | `false` | `true` through `prod` |
| `DATABASE_POOL_MAX_SIZE` | Hikari default | `10` |

```powershell
$env:SPRING_PROFILES_ACTIVE='dev'
mvn spring-boot:run
```

Run checks (Docker required for Testcontainers):

```powershell
mvn clean verify
```

## Social sign-in (optional)

Set `GOOGLE_CLIENT_ID`/`GOOGLE_CLIENT_SECRET` to enable Google sign-in. Without them the app runs with password sign-in only. Register `http://localhost:8080/login/oauth2/code/google` as the redirect URI in Google Cloud. Design and security decisions are in `docs/assignment-evidence/virtual-identity.md`.

## Containers

Start local PostgreSQL only:

```powershell
docker compose up -d postgres
```

Build and run the app:

```powershell
docker compose --profile app up --build
```

Compose does not publish PostgreSQL to the host. Its example password is for local use only.

## Operations

- Health: `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`
- OpenAPI: `/v3/api-docs`; Swagger UI: `/swagger-ui/index.html`
- Metrics: `/actuator/metrics` (authenticated)

Get `XSRF-TOKEN` through `GET /api/v1/auth/csrf`; include it as `X-XSRF-TOKEN` for state-changing requests.

## Deployment

Deploy the executable JAR or non-root Java 21 image behind HTTPS. Set `SPRING_PROFILES_ACTIVE=prod` and provide database credentials from the platform secret store. Restrict `FRONTEND_ORIGIN`; never bake credentials into images, source, or logs.

## Verification status

CI runs `mvn clean verify` with PostgreSQL. Local verification here is blocked: Maven dependency resolution is network-restricted and the supplied Maven wrapper does not start Maven. No local container, PostgreSQL integration, or full gameplay verification is claimed.
