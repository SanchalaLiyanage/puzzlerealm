# Puzzle Realm

> A full-stack puzzle platform where players solve timed challenges, rescue failed rounds through an external Fish Game API, earn rewards, and compete on leaderboards.

Puzzle Realm was built for **CIS045-3: Distributed Service Architectures**. It pairs a React single-page application with a Spring Boot REST API, PostgreSQL persistence, a transactional-outbox event pipeline, and an integration with the external [Fish Game API](https://marcconrad.com/uob/fish/doc.php).

## Contents

1. [Features](#features)
2. [Games and rules](#games-and-rules)
3. [Architecture](#architecture)
4. [Technology stack](#technology-stack)
5. [Repository layout](#repository-layout)
6. [Getting started](#getting-started)
7. [Configuration](#configuration)
8. [Frontend guide](#frontend-guide)
9. [Backend guide](#backend-guide)
10. [REST API reference](#rest-api-reference)
11. [Testing and CI](#testing-and-ci)
12. [Security and privacy](#security-and-privacy)
13. [Deployment](#deployment)
14. [Troubleshooting](#troubleshooting)
15. [Assignment evidence](#assignment-evidence)
16. [Credits, AI assistance and licence](#credits-ai-assistance-and-licence)

## Features

| Area | What it does |
| --- | --- |
| **CODEBREAK** | Deduce a secret digit code in a timed round with limited attempts. Each guess returns feedback. |
| **Word Scramble** | Unscramble a word at easy, medium or hard difficulty before the clock runs out. |
| **Ocean Quest** | Mission-based runs of generated challenges, with run history, stats and a mission leaderboard. |
| **Fish Rescue** | After an eligible failed round, solve a fish-and-chest counting puzzle (from the external Fish Game API) to resume the round with extra time. |
| **Virtual identity** | Password registration and login, optional Google OAuth, profile editing, avatar upload, public player profiles. |
| **Progression** | Reward points, a redeemable reward catalogue, achievements, per-game statistics and ranked leaderboards. |
| **Settings** | Appearance and gameplay preferences, password change, reset to defaults, data export. |
| **Admin** | Read-only event-pipeline view of the outbox (ADMIN role). |

## Games and rules

**CODEBREAK** uses unique digits and preserves leading zeros.

| Difficulty | Code length | Attempts |
| --- | --- | --- |
| Easy | 3 digits | 8 |
| Medium | 4 digits | 7 |
| Hard | 5 digits | 6 |

**Word Scramble** returns only the scrambled letters; the stored answer never leaves the server. Words come from `src/main/resources/wordscramble/words.txt`.

**Fish Rescue** (recovery flow):

1. A round times out or runs out of attempts. If it is eligible, the session enters `RECOVERY_PENDING`.
2. The player starts a Fish Rescue challenge. The backend fetches a puzzle from the Fish Game API.
3. A correct answer resumes the source round with extra time: **60 s** (easy), **45 s** (medium), **30 s** (hard). A wrong answer or lost rescue ends the round as failed.

Every submission carries a `requestId`, so a retried request returns the earlier result instead of being counted twice. Deadlines and attempt limits are enforced on the server.

## Architecture

```text
 Browser (React + TypeScript SPA)
        |  HTTPS / JSON, JSESSIONID cookie + X-XSRF-TOKEN
        v
 Spring Boot API  ------------------>  Fish Game API (external)
   |  feature modules                   timeout, retry, circuit breaker
   |  Spring Security sessions
   |  transactional services
   v
 PostgreSQL (Flyway migrations)
   |-- domain_event_outbox  <- written in the same transaction as game state
   |        |
   |   DomainEventDispatcher (scheduled, retry + backoff)
   |        v
   |   Idempotent projectors -> leaderboard, statistics, rewards, achievements
   `-- processed_domain_events (consumer + event id ledger)
```

Key design decisions:

- **Feature-oriented modules.** The backend is split by domain (`auth`, `game`, `codebreak`, `wordscramble`, `fishrescue`, `oceanquest`, `rewards`, `leaderboard`, `statistics`, `settings`, `event`, ...). The generic game engine knows nothing about specific games; each game plugs in through the `GamePuzzleInitializer` interface.
- **Transactional outbox.** State changes and their domain events commit atomically. A scheduled dispatcher delivers events at-least-once; projectors use a processed-events ledger so redelivery is a no-op. Read models are therefore eventually consistent (the dashboard can trail a finished game by one dispatcher cycle, default 5 s).
- **Anti-corruption layer for the external API.** `FishGameApiClient` is the only code that sees provider JSON. It applies a 3 s connect / 5 s read timeout, retries only timeouts and 5xx with backoff, and opens a circuit breaker after 5 failures (half-open probe after 30 s). Expected answers and reservation tokens stay in the database.
- **No database transaction during the external call.** Fish Rescue reserves state in a short transaction, calls the provider outside any transaction, then finalises atomically.
- **Server-derived identity.** The player always comes from the session, never from request parameters or bodies.

See [Assignment evidence](#assignment-evidence) for the detailed write-ups and sequence diagrams.

## Technology stack

| Layer | Technologies |
| --- | --- |
| Frontend | React 19, TypeScript 5.9, Vite 8, React Router 7, TanStack Query 5, Axios, Tailwind CSS 4, lucide-react, React Compiler |
| Backend | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA / Hibernate, Springdoc OpenAPI, Micrometer, Actuator, Maven |
| Data | PostgreSQL 16, Flyway (27 versioned migrations) |
| Testing | JUnit 5, Spring Security Test, Testcontainers, H2, Vitest, Testing Library, ESLint |
| Tooling | Docker / Docker Compose, GitHub Actions, Bruno API collection |

## Repository layout

```text
.
├── README.md                                   # This guide
├── frontend/puzzle-realm-frontend/             # React client
│   ├── src/app/                                # App shell, providers, router
│   ├── src/api/                                # Axios client + CSRF handling
│   ├── src/components/                         # Shared layout and UI components
│   ├── src/features/<feature>/                 # api/, components/, hooks/, logic/, pages/, tests
│   ├── src/styles/globals.css                  # Tailwind entry and theme
│   └── .env.example
└── puzzle-realm-backend/puzzle-realm-backend/  # Spring Boot API
    ├── src/main/java/com/puzzlerealm/backend/  # Feature modules (see Backend guide)
    ├── src/main/resources/
    │   ├── application{,-dev,-prod}.yml        # Configuration per profile
    │   ├── db/migration/                       # Flyway V1..V27
    │   └── wordscramble/words.txt              # Word dictionary
    ├── src/test/                               # Unit, web-slice and *IT integration tests
    ├── bruno/                                  # Ready-to-run API collection
    ├── config/application.example.yml          # Config template
    ├── docs/assignment-evidence/               # Architecture and assessment write-ups
    ├── docs/schema-redesign/                   # Consolidated schema notes
    ├── compose.yaml, Dockerfile
    └── .github/workflows/verify.yml            # CI
```

## Getting started

### Prerequisites

- **JDK 21**
- **Node.js 20+** and npm
- **Docker Desktop** (PostgreSQL container and Testcontainers)
- Maven 3.9+ (or the included `mvnw` wrapper)

### 1. Start PostgreSQL

```powershell
cd puzzle-realm-backend/puzzle-realm-backend
docker compose up -d postgres
```

This creates a `puzzlerealm` database with development-only credentials (`puzzlerealm` / `puzzlerealm`). **Compose does not publish port 5432 to the host.** To run the backend on the host (step 2), either expose the port yourself (for example, add `ports: ["5432:5432"]` to the `postgres` service in a local override file) or point `DATABASE_URL` at another local PostgreSQL instance.

### 2. Run the backend

```powershell
cd puzzle-realm-backend/puzzle-realm-backend
$env:SPRING_PROFILES_ACTIVE = 'dev'
mvn spring-boot:run
```

The API listens on `http://localhost:8080`. Flyway applies all migrations on startup.

### 3. Run the frontend

```powershell
cd frontend/puzzle-realm-frontend
Copy-Item .env.example .env
npm ci
npm run dev
```

Open `http://localhost:5173`. In development Vite proxies `/api`, `/oauth2` and `/login/oauth2` to the backend.

### Run everything backend-side in containers (optional)

```powershell
cd puzzle-realm-backend/puzzle-realm-backend
docker compose --profile app up --build
```

This starts PostgreSQL and the API (profile `prod`, so secure-cookie and HTTPS expectations apply; see [Deployment](#deployment)). Run the frontend separately.

## Configuration

### Frontend

| Variable | Default | Purpose |
| --- | --- | --- |
| `VITE_API_BASE_URL` | `http://localhost:8080` | Base URL of the backend API. |

### Backend

All settings come from environment variables. Never commit `.env` files, OAuth secrets or production database URLs.

| Variable | Dev default | Purpose |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` enables Swagger UI; `prod` hardens cookies and disables docs. |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/puzzlerealm` | JDBC URL. |
| `DATABASE_USERNAME` / `DATABASE_PASSWORD` | `puzzlerealm` | Database credentials (required in prod). |
| `DATABASE_POOL_MAX_SIZE` | Hikari default (10 in prod) | Connection pool size. |
| `FRONTEND_ORIGIN` | `http://localhost:5173` | The one browser origin allowed by CORS. |
| `SESSION_COOKIE_SECURE` | `false` | `true` behind HTTPS (forced on by `prod`). |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | unset | Enables Google sign-in; without them only password login is offered. |
| `FISH_GAME_API_URL` | Marc Conrad's endpoint | Overrides the Fish Rescue provider URL. |
| `LOGIN_LOCKOUT_MAX_ATTEMPTS` | `5` | Failed logins before lockout. |
| `LOGIN_LOCKOUT_DURATION` | `PT15M` | Lockout duration (ISO-8601). |

Google OAuth redirect URI to register in Google Cloud:

```text
http://localhost:8080/login/oauth2/code/google
```

Other tunables (outbox polling `app.outbox.fixed-delay`, rate limits, per-difficulty game settings) are in `application.yml`; see also `config/application.example.yml`.

## Frontend guide

The client is organised by feature. Each folder under `src/features/` owns its API calls, hooks, pure logic (unit-tested), components and pages. Shared game plumbing (countdown, round lifecycle, HUD, result panel) lives in `features/game-session`.

| Route | Access | Page |
| --- | --- | --- |
| `/` , `/games` | Public | Landing page, game catalogue |
| `/login`, `/signup` | Guests only | Authentication (signed-in users are redirected) |
| `/leaderboard`, `/events`, `/about` | Everyone | Layout adapts to signed-in state |
| `/dashboard` | Signed in | Stats, daily quest banner |
| `/play` | Signed in | Game lobby: start CODEBREAK or Word Scramble |
| `/play/codebreak/:sessionId` | Signed in | CODEBREAK round |
| `/play/word-scramble/:sessionId` | Signed in | Word Scramble round |
| `/games/ocean-quest`, `/games/ocean-quest/run/:runId` | Signed in | Ocean Quest missions and run |
| `/rewards` | Signed in | Rewards, redemptions, achievements |
| `/profile`, `/settings` | Signed in | Profile and avatar; preferences and security |

Server state is managed with TanStack Query; the Axios client in `src/api` handles the CSRF bootstrap and credentials automatically.

Scripts (run in `frontend/puzzle-realm-frontend`):

| Command | Purpose |
| --- | --- |
| `npm run dev` | Dev server with HMR on port 5173 |
| `npm run build` | Type-check (`tsc -b`) and production build to `dist/` |
| `npm run preview` | Serve the production build locally |
| `npm run lint` | ESLint |
| `npm run test` / `test:watch` | Vitest, single run / watch mode |

## Backend guide

Packages under `com.puzzlerealm.backend`:

| Package | Responsibility |
| --- | --- |
| `auth` | Registration, login, sessions, lockout, Google OAuth, player profile and avatars |
| `security`, `config`, `common` | Security filters, CSRF, CORS, rate limiting, shared error handling (RFC 9457 `ProblemDetail`) |
| `game` | Generic session/round engine, deadlines, failure and completion handling |
| `codebreak`, `wordscramble` | Game-specific rules, puzzle generation, submission and scoring |
| `fishrescue`, `fishgame` | Recovery challenges, and the external API client (anti-corruption layer) |
| `oceanquest` | Missions, runs, challenges, mission leaderboard |
| `event` | Outbox recorder, dispatcher, audit listener, event type names |
| `leaderboard`, `statistics`, `rewards` | Event-driven read models and reward catalogue |
| `settings` | Preferences and password change |
| `admin` | Event-pipeline inspection |

Within a feature, code follows `api` (OpenAPI-annotated interface) → `controller` → `service` → `repository` → `entity`, with `dto` and `domain` for contracts and rules. Schema changes are only made through new Flyway migrations; Hibernate validates the schema and never alters it in production.

## REST API reference

All endpoints are under `/api/v1`. Interactive docs (dev profile): Swagger UI at `http://localhost:8080/swagger-ui/index.html`, OpenAPI JSON at `/v3/api-docs`. Errors use `ProblemDetail` with a machine-readable `code`.

| Area | Endpoints |
| --- | --- |
| **Auth** `/auth` | `GET /csrf`, `POST /register`, `POST /login`, `POST /logout`, `GET /me`, `GET /providers` |
| **Players** `/players` | `GET /me`, `PATCH /me`, `GET /{username}`, `PUT /me/avatar`, `DELETE /me/avatar`, `GET /{username}/avatar`, `GET /me/statistics` |
| **Game sessions** `/game-sessions` | `POST /`, `GET /active`, `GET /{id}`, `GET /{id}/round`, `POST /{id}/round/timeout`, `POST /{id}/abandon` |
| **CODEBREAK** `/codebreak/sessions` | `GET /{id}/round`, `POST /{id}/guesses`, `GET /{id}/guesses` |
| **Word Scramble** `/word-scramble/sessions` | `GET /{id}/round`, `POST /{id}/answers`, `GET /{id}/attempts` |
| **Fish Rescue** `/fish-rescue/challenges` | `POST /`, `GET /{id}`, `POST /{id}/answers`, `GET /{id}/result` |
| **Ocean Quest** `/ocean-quest` | `GET /missions`, `POST /missions/{code}/runs`, `GET /runs`, `GET /runs/{id}`, `POST /runs/{id}/challenge`, `POST /runs/{id}/challenges/{cid}/answers`, `POST /runs/{id}/abandon`, `GET /stats`, `GET /leaderboard` |
| **Leaderboard** `/leaderboard` | `GET /` (filter by game and period) |
| **Rewards** `/rewards` | `GET /`, `POST /redemptions` |
| **Settings** `/settings` | `GET /`, `PUT /`, `DELETE /` (reset), `POST /password` |
| **Admin** `/admin` | `GET /event-pipeline` (ADMIN) |

Operational endpoints: `/actuator/health` (plus `/liveness`, `/readiness`) and authenticated `/actuator/metrics`.

### Session and CSRF flow

Private endpoints use the server-issued `JSESSIONID` cookie. Before the first state-changing request, call `GET /api/v1/auth/csrf`, then send the `XSRF-TOKEN` cookie value in an `X-XSRF-TOKEN` header. The frontend client does this for you.

The [Bruno collection](puzzle-realm-backend/puzzle-realm-backend/bruno) covers every workflow. Open the folder in Bruno and select the `local` environment.

## Testing and CI

```powershell
# Frontend
cd frontend/puzzle-realm-frontend
npm run lint; npm run test; npm run build

# Backend (Docker required for Testcontainers)
cd puzzle-realm-backend/puzzle-realm-backend
mvn clean verify
```

- Backend: unit tests, web-slice tests and `*IT` integration tests (full win flows, idempotent projector redelivery, lifecycle and recovery).
- Frontend: Vitest + Testing Library for pages and pure game logic.
- CI (`.github/workflows/verify.yml`) runs `mvn -B clean verify` against a PostgreSQL 16 service on every push and pull request.

## Security and privacy

- Server-side sessions; `HttpOnly`, `SameSite=Lax` cookies, `Secure` in production.
- CSRF protection on all browser mutations.
- Login lockout (5 failures → 15 minutes by default) and request rate limiting.
- Player identity derived from the session; owner-scoped queries and row locks on game sessions.
- Avatar uploads validated by type and size; request body size limits.
- Correct answers, provider answers and reservation tokens are never serialised to clients; event payloads carry ids, never credentials.
- Production disables Swagger/OpenAPI UI, requires HTTPS and a precise `FRONTEND_ORIGIN`, and expects secrets from a secret store.

## Deployment

1. Build the backend JAR (`mvn clean package`) or use the provided non-root Java 21 `Dockerfile`; run it behind an HTTPS reverse proxy.
2. Provide `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` from your platform's secret store.
3. Set `SPRING_PROFILES_ACTIVE=prod` and `FRONTEND_ORIGIN` to the exact deployed frontend origin. The cookie must be `Secure`, so serve over HTTPS.
4. Add Google credentials only if social login is wanted.
5. Build the frontend with `VITE_API_BASE_URL` pointing at the deployed API (`npm run build`) and host `dist/` as static files.
6. Monitor `/actuator/health`; do not expose management endpoints publicly.

The `docker compose --profile app` setup is for local trials only: it uses the example database password and runs the `prod` profile over plain HTTP.

## Troubleshooting

| Symptom | Likely cause / fix |
| --- | --- |
| Backend cannot connect to PostgreSQL on startup | Compose does not publish port 5432; expose it or set `DATABASE_URL`. |
| `403` on `POST`/`PUT`/`DELETE` from a tool | Missing CSRF token: call `GET /api/v1/auth/csrf` and send `X-XSRF-TOKEN`. |
| Browser CORS error | `FRONTEND_ORIGIN` must exactly match the page origin (scheme, host, port). |
| Google button missing | `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` not set. |
| Integration tests fail to start | Docker is not running (Testcontainers). |
| Stats or rewards lag after a game | Expected: projections update on the next outbox dispatch (about 5 s). |
| Fish Rescue unavailable | Provider down or circuit open; the API returns a safe error and recovers after the half-open probe. |

## Assignment evidence

Detailed design write-ups live in [`puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/`](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence):

| Topic | Document |
| --- | --- |
| Modular design and boundaries | [backend-architecture.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/backend-architecture.md) |
| Event-driven programming | [event-driven-architecture.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/event-driven-architecture.md) |
| External API interoperability | [external-api-interoperability.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/external-api-interoperability.md) |
| Virtual identity and security | [virtual-identity.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/virtual-identity.md) |
| Gameplay and recovery lifecycle | [gameplay-lifecycle.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/gameplay-lifecycle.md) |
| Word Scramble, Rewards, Settings | [word-scramble.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/word-scramble.md), [rewards.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/rewards.md), [settings.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/settings.md) |
| Testing record and acceptance | [testing-evidence.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/testing-evidence.md), [backend-acceptance-report.md](puzzle-realm-backend/puzzle-realm-backend/docs/assignment-evidence/backend-acceptance-report.md) |

## Credits, AI assistance and licence

- **Fish Game API**: puzzle provider by Marc Conrad, University of Bedfordshire, accessed only through the backend `FishGameApiClient`.
- **Open-source dependencies** (Spring, Flyway, PostgreSQL, Testcontainers, React, TanStack Query, Axios, Tailwind CSS, Vite, Vitest and others) are used under their own licences.
- **Generative AI** assistants were used for code generation, refactoring, testing and documentation. The submitting author must review AI-assisted changes and declare the specific areas required by the assignment brief.
- **Licence**: none declared for this coursework repository. Do not reuse or distribute the code without the author's permission and applicable university policy.
