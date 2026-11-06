# Backend architecture: software design principles

Puzzle Realm is a Spring Boot **modular monolith** (Java 21) with a React/TypeScript client that talks to it over REST/JSON.

```mermaid
flowchart LR
  Client[React client] -->|HTTPS REST + session cookie + CSRF header| Controllers
  Controllers[Thin controllers] --> Services[Feature services]
  Services --> Repos[(PostgreSQL via repositories)]
  Services -->|publish| Events[Domain events]
  Events --> Outbox[(Transactional outbox)]
  Outbox --> Dispatcher[Scheduled dispatcher]
  Dispatcher --> Projectors[Leaderboard / statistics / rewards / achievements]
  Services --> Fish[Fish Game API client]
```

## Cohesion: one reason to change per module

Each feature package owns everything about one capability and exposes it in the same layers:
`api` (HTTP contract interface) → `controller` (thin adapter) → `service` (use cases) → `repository` / `entity` / `domain`.

| Package | Single responsibility |
| --- | --- |
| `auth` | Accounts, credentials, player profile, current-player resolution |
| `game` | Session and round lifecycle, difficulty rules, timeouts |
| `codebreak`, `wordscramble`, `oceanquest` | Rules and scoring of one game each (plug into `game` through `GamePuzzleInitializer`) |
| `fishrescue` | Recovery challenge that gives a failed round a second chance |
| `fishgame` | Anti-corruption layer around the third-party Fish Game API |
| `leaderboard`, `statistics`, `rewards` | Read models built from events |
| `event` | Event models, transactional outbox, dispatcher, audit listener |
| `security` | Filters, session/CSRF configuration, current user |
| `admin` | Role-protected operational endpoints |

Controllers contain no business logic and never import repositories. That rule is enforced by `ModuleBoundaryTest`, so the build fails if it is broken.

## Coupling: dependencies point one way

* **Dependency inversion between `game` and `fishrescue`.** `game` owns two small ports, `RecoveryEligibilityPolicy` and `RecoveryStatusSource`. Fish Rescue implements them (`FishRescueEligibilityService`, `FishRescueRecoveryStatusSource`). Dependencies therefore run `fishrescue → game` only. The earlier two-way dependency (a package cycle) was removed, and `ModuleBoundaryTest` fails the build if `game` imports `fishrescue` again.
* **Strategy / open-closed.** Adding a game means adding a `GamePuzzleInitializer`; `GameSessionServiceImpl` does not change.
* **Event contract is dependency-free.** The `event` package imports no feature module (game type and difficulty travel as plain names), so there is no `event` ↔ `game` cycle; `ModuleBoundaryTest` enforces it.
* **Event decoupling.** Scores, statistics, rewards and achievements are produced by *reacting* to events, so the game services do not call them.
* **One seam for identity.** Feature services call `CurrentPlayer.id()` instead of reaching into auth repositories.
* **Constructor injection everywhere**, no field injection, so every collaborator is explicit and mockable.

### Known trade-offs (stated honestly)

* Several features (`rewards`, `leaderboard`, `statistics`) read `auth`/`game` repositories directly. This is a pragmatic read-model shortcut inside one deployable. With microservices each would need its own data and an API.
* `game-session` and `fish-rescue` front-end modules are shared UI used by several games; they are treated as shared modules rather than strictly independent features.
* A modular monolith was chosen over microservices because one team, one database and strong transactional guarantees (outbox) matter more here than independent scaling.

## Fish Rescue flow

Reservation, provider call and finalisation are separate steps. The HTTP call to the provider happens **outside** any database transaction, so a slow provider never holds a database connection or lock.
