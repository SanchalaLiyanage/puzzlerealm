# Puzzle Realm

> A full-stack puzzle platform where players solve timed challenges, build a persistent profile, earn rewards, and compete on leaderboards.

Puzzle Realm was developed for **CIS045-3: Distributed Service Architectures**. It combines a React single-page application with a Spring Boot API, PostgreSQL persistence, event-driven projections, and the external [Fish Game API](https://marcconrad.com/uob/fish/doc.php).

## Contents

- [What players can do](#what-players-can-do)
- [Architecture](#architecture)
- [Technology](#technology)
- [Repository layout](#repository-layout)
- [Quick start](#quick-start)
- [Configuration](#configuration)
- [API and operations](#api-and-operations)
- [Testing and quality checks](#testing-and-quality-checks)
- [Security and privacy](#security-and-privacy)
- [Deployment](#deployment)
- [Assignment evidence](#assignment-evidence)

## What players can do

| Area | Capability |
| --- | --- |
| **CODEBREAK** | Crack a secret code within a timed, attempt-limited round. |
| **Word Scramble** | Unscramble words at easy, medium, or hard difficulty. |
| **Ocean Quest** | Take mission-based runs, answer generated challenges, and track mission progress. |
| **Fish Rescue** | Earn a recovery chance after an eligible failed round by solving a puzzle from the external Fish Game API. |
| **Identity** | Register, sign in with a password or optional Google OAuth, manage a profile and avatar, and update preferences. |
| **Progression** | Earn rewards and achievements, view statistics, and compare scores in leaderboards. |

## Architecture

```text
Browser (React + TypeScript)
        |  HTTPS / JSON, cookies and CSRF token
        v
Spring Boot API -----------> Fish Game API
        |                       (Fish Rescue challenges)
        +-- Server-side sessions / Spring Security
        +-- Game and profile modules
        +-- Transactional outbox and event dispatcher
        v
PostgreSQL <--- Flyway migrations
        |
        +-- Idempotent projections: rewards, statistics, leaderboards, achievements
```

The backend is organised by feature rather than technical layer. Game mutations are transactional; lifecycle events are captured in an outbox and consumed by idempotent projectors. This keeps scoring and game state reliable while allowing read models such as rewards and leaderboards to evolve independently.

## Technology

| Layer | Main technologies |
| --- | --- |
| Frontend | React 19, TypeScript, Vite, React Router, TanStack Query, Tailwind CSS, Axios, Vitest |
| Backend | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, Springdoc OpenAPI, Maven |
| Data | PostgreSQL 16, Flyway |
| Quality | JUnit 5, Spring Security Test, Testcontainers, H2, ESLint, Testing Library |
| Operations | Docker Compose, Spring Boot Actuator |

## Repository layout

```text
.
+-- frontend/puzzle-realm-frontend/       # React client
|   +-- src/features/                     # Feature-owned UI, API clients, logic and tests
|   +-- src/components/                   # Shared UI and layout components
|   `-- .env.example                      # Frontend configuration template
+-- puzzle-realm-backend/puzzle-realm-backend/
|   +-- src/main/java/                    # Spring Boot feature modules
|   +-- src/main/resources/db/migration/  # Versioned Flyway schema migrations
|   +-- src/test/                         # Unit, web and integration tests
|   +-- bruno/                            # Ready-to-run API collection
|   +-- docs/assignment-evidence/         # Design and assessment evidence
|   `-- compose.yaml                      # PostgreSQL and optional backend containers
`-- README.md                             # This guide
```

## Quick start

### Prerequisites

- **JDK 21**
- **Node.js 20+** and npm
- **Docker Desktop** (recommended for PostgreSQL and integration tests)
- **Maven 3.9+**, or use the included Maven wrapper

### 1. Start PostgreSQL

From the backend directory, start the database container:

```powershell
cd puzzle-realm-backend/puzzle-realm-backend
docker compose up -d postgres
```

This creates a local database named `puzzlerealm` using the development-only credentials shown in [Configuration](#configuration). Compose does not publish PostgreSQL to the host. For a host-run backend, provide an accessible local PostgreSQL database with the same settings or override the environment variables.

### 2. Run the backend

```powershell
cd puzzle-realm-backend/puzzle-realm-backend
$env:SPRING_PROFILES_ACTIVE = 'dev'
mvn spring-boot:run
```

The API starts at `http://localhost:8080`. Flyway automatically applies all schema migrations on startup.

### 3. Run the frontend

In a new terminal:

```powershell
cd frontend/puzzle-realm-frontend
Copy-Item .env.example .env
npm ci
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api`, `/oauth2`, and `/login/oauth2` requests to the backend during development.

### Run the backend in containers (optional)

```powershell
cd puzzle-realm-backend/puzzle-realm-backend
docker compose --profile app up --build
```

This starts PostgreSQL and the API. Run the frontend separately for hot-reload development.

## Configuration

### Frontend

Copy [`frontend/puzzle-realm-frontend/.env.example`](frontend/puzzle-realm-frontend/.env.example) to `.env` when an explicit API base URL is needed.

| Variable | Default | Purpose |
| --- | --- | --- |
| `VITE_API_BASE_URL` | `http://localhost:8080` | Base URL used by the client API layer. |

### Backend

The application reads configuration from environment variables. Never commit a local `.env`, production credentials, OAuth secrets, or a production database URL.

| Variable | Development value / default | Purpose |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` | Selects development or production behaviour. |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/puzzlerealm` | JDBC database connection string. |
| `DATABASE_USERNAME` | `puzzlerealm` | Database user. |
| `DATABASE_PASSWORD` | `puzzlerealm` | Database password. |
| `FRONTEND_ORIGIN` | `http://localhost:5173` | Exact browser origin permitted by CORS. |
| `SESSION_COOKIE_SECURE` | `false` locally | Set to `true` behind HTTPS; enabled by the production profile. |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | unset | Enables optional Google sign-in. |
| `FISH_GAME_API_URL` | Marc Conrad Fish API endpoint | Overrides the Fish Rescue provider endpoint. |
| `DATABASE_POOL_MAX_SIZE` | `10` in production | Hikari connection-pool maximum. |

For Google OAuth, register this redirect URI with Google Cloud:

```text
http://localhost:8080/login/oauth2/code/google
```

## API and operations

With the development profile active, interactive API documentation is available at:

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI document: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/actuator/health`

The API is versioned under `/api/v1`. The Bruno collection in [`bruno/`](puzzle-realm-backend/puzzle-realm-backend/bruno) contains sample requests for every major workflow.

| API group | Base path | Purpose |
| --- | --- | --- |
| Authentication | `/api/v1/auth` | CSRF bootstrap, registration, login/logout, account and OAuth provider discovery. |
| Players | `/api/v1/players` | Profile, avatar, and public player identity. |
| Game sessions | `/api/v1/game-sessions` | Create, inspect, time out, and abandon standard game rounds. |
| CODEBREAK | `/api/v1/codebreak/sessions` | Retrieve a round, submit guesses, and read guess history. |
| Word Scramble | `/api/v1/word-scramble/sessions` | Retrieve a round, submit answers, and read attempts. |
| Fish Rescue | `/api/v1/fish-rescue/challenges` | Start, answer, and retrieve recovery challenges. |
| Ocean Quest | `/api/v1/ocean-quest` | Missions, runs, challenges, scores, history, and mission leaderboard. |
| Rewards and leaderboard | `/api/v1/rewards`, `/api/v1/leaderboard` | Reward redemptions and ranked scores. |
| Settings and statistics | `/api/v1/settings`, `/api/v1/players/me/statistics` | Player preferences, account updates, and performance data. |

### Session and CSRF flow

Private endpoints use the server-issued `JSESSIONID` cookie. Before a state-changing browser request, bootstrap CSRF protection with `GET /api/v1/auth/csrf`, then send the `XSRF-TOKEN` cookie value in the `X-XSRF-TOKEN` header. The frontend API client does this as part of its normal request flow.

## Testing and quality checks

Run frontend checks from `frontend/puzzle-realm-frontend`:

```powershell
npm run lint
npm run test
npm run build
```

Run backend checks from `puzzle-realm-backend/puzzle-realm-backend`:

```powershell
mvn clean verify
```

The Maven verification lifecycle includes unit tests and `*IT` integration tests. Integration tests use Testcontainers and therefore require Docker. The frontend has focused component and logic tests via Vitest and Testing Library.

## Security and privacy

- Server-side sessions authenticate private API requests; player identity is derived on the server, not trusted from the request body.
- CSRF protection is enabled for browser mutations.
- Password login includes lockout and request-rate-limit protections.
- Session cookies are `HttpOnly`, `SameSite=Lax`, and secure in production.
- Avatar uploads are restricted by type and size; request bodies have server-side limits.
- Expected answers, provider answers, and Fish Rescue reservation details are not exposed through public API responses.
- Production disables Swagger/OpenAPI UI and requires HTTPS, a trusted `FRONTEND_ORIGIN`, and secret-managed credentials.

## Deployment

Deploy the executable JAR or a Java 21 container behind an HTTPS reverse proxy.

1. Provision PostgreSQL and set `DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD` from the platform secret store.
2. Set `SPRING_PROFILES_ACTIVE=prod`, a precise `FRONTEND_ORIGIN`, and valid secure-cookie settings.
3. Supply Google OAuth credentials only if social login is enabled.
4. Publish the Vite build as static assets and configure its API base URL for the deployed API.
5. Monitor `/actuator/health` and the authenticated metrics endpoint; never expose management endpoints more broadly than needed.

## Assignment evidence

The backend includes focused evidence documents for the assessed architecture and implementation decisions:

| Topic | Evidence |
| --- | --- |
| Modular design and boundaries | [Backend architecture](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/backend-architecture.md) |
| Event-driven programming | [Event-driven architecture](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/event-driven-architecture.md) |
| External interoperability | [Fish Game API interoperability](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/external-api-interoperability.md) |
| Virtual identity and security | [Virtual identity](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/virtual-identity.md) |
| Gameplay and recovery lifecycle | [Gameplay lifecycle](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/gameplay-lifecycle.md) |
| Testing record | [Testing evidence](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/testing-evidence.md) |
| Acceptance status | [Backend acceptance report](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/backend-acceptance-report.md) |

## Third-party software and AI assistance

This section is deliberately transparent and should be reviewed by the submitting author before assessment.

- **Fish Game API**: Puzzle provider by Marc Conrad, University of Bedfordshire. It is accessed only through the backend `FishGameApiClient`.
- **Open-source dependencies**: Spring Boot, Spring Security, Spring Data JPA, Flyway, PostgreSQL, Testcontainers, React, React Router, TanStack Query, Axios, Tailwind CSS, Vite, Vitest, and their transitive dependencies are used under their respective licences.
- **Generative AI**: AI assistants were used during development for code generation, refactoring, testing, and documentation. The submitting author must review every AI-assisted change, run the relevant checks, and declare the specific assisted areas required by the assignment brief.
- **Original work**: The submitting author must identify their own design and implementation contributions before submission.

## License

No license has been declared for this coursework repository. Do not reuse or distribute its source code without the author’s permission and any applicable university policy.
