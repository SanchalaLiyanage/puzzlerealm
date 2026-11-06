# Rewards module: how it maps to the four assignment themes

Backend package `com.puzzlerealm.backend.rewards`; frontend feature `src/features/rewards`. Written by the student;
AI assistance (Claude) was used for code generation and is acknowledged here per the brief.

## Low coupling and high cohesion
- Rewards owns its own tables (`reward_ledger_entries`, `reward_redemptions`, `reward_achievement_unlocks`, migration V22).
  It never reads or writes another module's tables except `game_sessions` (read-only, to label the game) and the shared
  `processed_domain_events` ledger.
- It does not call the game services. It learns about wins only through outbox events (`ROUND_SOLVED`,
  `OCEAN_QUEST_CHALLENGE_SOLVED`), so a game can change without touching Rewards.
- Cohesive pieces: `RewardItem` (catalogue rules), `RewardAchievement` (pure rules over `PlayerRewardStats`),
  `RewardsProjector` (event in), `RewardsService` (use cases), `RewardsController` (HTTP only).
- Alternative considered: reading `score_awards` from the leaderboard module. Rejected, because it would couple two read
  models and let a leaderboard schema change break spending.

## Event-driven programming
- Consumes: `ROUND_SOLVED`, `OCEAN_QUEST_CHALLENGE_SOLVED` (via `RewardsProjector`, `@EventListener` on the dispatched outbox event).
- Produces: `REWARD_REDEEMED`, `REWARD_ACHIEVEMENT_UNLOCKED`, recorded through `DomainEventOutboxService` in the same
  transaction as the state change (transactional outbox).
- Delivery is at-least-once, so crediting is idempotent: processed-events ledger plus a unique `event_id` on the ledger row.
- Frontend: points arrive asynchronously, so the overview query refetches on mount (`useRewards`).

## Interoperability
- REST/JSON contract `GET /api/v1/rewards` and `POST /api/v1/rewards/redemptions`, documented in OpenAPI (`@Tag`).
- Errors use RFC 9457 `ProblemDetail` with a machine-readable `code`; the frontend surfaces the server's reason.
- The upstream Fish Game API is not used by Rewards directly; it reaches Rewards indirectly as game wins and outcomes.

## Virtual identity
- The player is always taken from the session cookie (`CurrentUserProvider`), never from a parameter, so one player cannot
  read or spend another's points.
- State-changing requests need the CSRF token (cookie + `X-XSRF-TOKEN` header, already configured in `SecurityConfig`).
- Spending locks the player's profile row (`findByIdForUpdate`), so two tabs cannot overspend one balance.
- Alternative considered: a stored balance column. Rejected in favour of a derived balance from an append-only ledger,
  which cannot drift from the history.

## Testing
- `RewardsProjectorTest`: crediting, redelivery idempotency, zero-point and unrelated events.
- `RewardsServiceTest`: balance rules, per-player limit, ledger and outbox writes, unknown code, achievement progress.
- `RewardsPage.test.tsx`: store, filters, confirm-then-redeem, server rejection, tabs, error/loading states.

## Known limits
- Redeemed perks (extra time, life, hints) are stored in the player's collection; applying them inside a running game is
  not wired yet. Premium Badge is stored but not yet displayed on the profile page.
- Migration V22 has not been run against PostgreSQL in this environment (no Docker available); it uses the same constructs as V21.
