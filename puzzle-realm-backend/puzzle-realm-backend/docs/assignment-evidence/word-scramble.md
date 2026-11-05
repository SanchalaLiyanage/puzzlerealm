# Word Scramble: assignment evidence (CIS045-3)

Package roots: `com.puzzlerealm.backend.wordscramble`, `.game`, `.event`, `.statistics`, `.fishrescue`.

## 1. Low coupling and high cohesion

| Evidence | Where |
|---|---|
| The generic engine knows no game. A game plugs in through one interface. | `game.service.GamePuzzleInitializer` (`supportedGameType`, `initializePuzzle`, optional `roundDuration`); `GameSessionServiceImpl.start` selects the initializer by `GameType` |
| Word Scramble owns its rules, dictionary, scoring and answers; nothing else does. | `wordscramble.config.WordScrambleProperties`, `domain.WordDictionary`, `domain.WordScramblePuzzleGenerator`, `service.WordScrambleScoringService`, `service.WordScrambleSubmissionService` |
| Shared lifecycle logic is reused, not copied: expiry, exhaustion hand-off to Fish Rescue, completion. | `game.service.RoundFailureService.expire/exhaust`, `GameRoundCompletionService.complete`, `RecoveryContinuationTransition.resume` |
| Statistics are a separate module that depends only on delivered events. | `statistics.service.PlayerStatisticsProjector` (no import from `wordscramble` or `codebreak`) |
| Frontend: API, hooks, logic and components are separate; shared game code lives in `features/game-session`. | `word-scramble/api`, `hooks`, `logic`, `components`; `game-session/hooks/useRoundLifecycle.ts`, `components/GameHud.tsx`, `GameResultPanel.tsx` |

## 2. Event-driven programming

Flow: state change and event publish happen in one transaction, the outbox row commits with it, a scheduler delivers it, a consumer applies it exactly once.

| Event (class) | Published by |
|---|---|
| `RoundActivatedEvent` | `GameSessionServiceImpl.start` |
| `WordScrambleAnswerSubmittedEvent` (no answer text) | `WordScrambleSubmissionService.submit` |
| `RoundSolvedEvent` (completed) | `WordScrambleSubmissionService.submit` |
| `RoundExpiredEvent`, `LifeLostEvent`, `RecoveryOfferedEvent`, `RoundFailedEvent` (timed out, exhausted, failed) | `RoundFailureService.expire/exhaust/fail` |
| `RoundFailedEvent` after a lost rescue | `FishRescueChallengeService.endRecovery` |
| `RecoveryGrantedEvent` (recovery completed) | `FishRescueChallengeService.answer` |

* Transactional outbox: `event.outbox.OutboxEventRecorder` appends a `domain_event_outbox` row inside the publishing transaction; `DomainEventDispatcher` delivers with retry and exponential back-off.
* Idempotent consumption: `PlayerStatisticsProjector.on` checks and inserts into `processed_domain_events` (unique `consumer,event_id`) in the same transaction as the statistics update. Verified by `PlayerStatisticsProjectorTest.redeliveringTheSameEventIsANoOp` and `WordScrambleLifecycleIT.fullWinFlow...` (replayed delivery).
* Delivery is eventually consistent: the dashboard can trail a finished game by one dispatcher cycle (`app.outbox.fixed-delay`, default 5 s).

## 3. Interoperability

* External Fish API (Marc Conrad): `fishgame.client.FishGameApiClient` (timeouts, retry, circuit breaker) called outside any DB transaction by `FishRescueChallengeService.start`; the image URL and counts are validated before use. The answer is validated only on the server.
* Documented REST contract (OpenAPI via `WordScrambleApi`) consumed by an independent React client; JSON field names are asserted in `WordScrambleHttpFlowIT`.
* Provider failure leaves the game recoverable: `WordScrambleLifecycleIT.fishApiOutageLeavesTheGameRecoverableAndARetrySucceeds`.

## 4. Virtual identity

* Authenticated session cookie plus CSRF; ownership is never taken from the request. `WordScrambleSubmissionService.playerId()` resolves the player from `CurrentUserProvider`; every query is `findByIdAndPlayerId[ForUpdate]`.
* Other players receive 404, not 403 (`WordScrambleHttpFlowIT`, `WordScrambleLifecycleIT.anotherPlayerCannotReadOrAnswerMySession`).
* Per-player progress: XP/level (`PlayerProfile.awardExperience`) and statistics (`PlayerGameStatistics`, `GET /api/v1/players/me/statistics`).

## Game rules and defaults (configurable, `app.word-scramble.*`)

| Difficulty | Letters | Attempts | Time |
|---|---|---|---|
| EASY | 3–4 | 5 | 120 s |
| MEDIUM | 5–6 | 4 | 90 s |
| HARD | 7–9 | 3 | 60 s |

Score = base (100/200/300) + 10 per unused attempt + seconds left. Fish Rescue after exhaustion restores the same puzzle, the attempts already used, `+2` attempts (`app.fish-rescue.reward.bonus-attempts`) and 60/45/30 s by difficulty. One rescue per round.

## Defects found and fixed while integrating

* Exhausting attempts ended the game without offering Fish Rescue (`fail` instead of `exhaust`).
* A solved Word Scramble round gave no score, XP or event.
* A round that expired with no recovery left the session ACTIVE and unplayable; it now ends as FAILED with `RoundFailedEvent`.
* A wrong or late Fish Rescue answer left the source round EXPIRED and, for late answers, the expiry was rolled back.
* Round duration was hard-coded per difficulty for all games; now supplied by each game plug-in.

## Test evidence

* Unit: `WordDictionaryTest`, `WordScramblePuzzleGeneratorTest`, `WordScrambleScoringServiceTest`, `WordScrambleSubmissionServiceTest` (18), `WordScrambleSessionStartTest`, `WordScrambleRescueOutcomeTest`, `OutboxEventRecorderTest`, `PlayerStatisticsProjectorTest`, `WordScrambleControllerTest`.
* PostgreSQL integration (`mvn verify`, Docker or `PUZZLEREALM_IT_DATABASE_URL`): `WordScrambleLifecycleIT` (8; concurrency, timeout race, rescue, statistics) and `WordScrambleHttpFlowIT` (2; cookies, CSRF, contract).
* Frontend (Vitest): `answer.test.ts`, `WordScramblePage.test.tsx`, lobby tests.

## References and AI disclosure

* Spring Boot 3.5, Spring Security, Flyway, PostgreSQL, React 19, TanStack Query, Vitest, Testing Library, Tailwind: public documentation and libraries under their licences.
* Fish game API: https://marcconrad.com/uob/fish/api.php (supplied by the module).
* The implementation, tests and this document were produced with the assistance of Claude (Anthropic) under the student's direction. Declare this in the submission according to the module's AI-use rules; review and be able to explain every class listed above. No AI-written assessment video is provided.
