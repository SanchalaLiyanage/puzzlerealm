# Settings module: how it maps to the four assignment themes

Backend package `com.puzzlerealm.backend.settings`; frontend feature `src/features/settings`. AI assistance (Claude) was
used for code generation and is acknowledged here per the brief.

## What the page offers
| Section | Persisted where | Effect in the app |
|---|---|---|
| Profile (display name, avatar) | existing `PATCH /api/v1/players/me` | header, leaderboard, greetings (caches refreshed) |
| Appearance (text size, reduce motion) | `player_settings` | root font size + `data-reduced-motion`, applied app-wide by `AppearanceEffects`, live preview while editing |
| Gameplay (preferred difficulty) | `player_settings` | the game lobby starts on it |
| Notifications (3 switches) | `player_settings` | stored preferences; no sender exists yet (see limits) |
| Privacy (show on leaderboards) | `player_settings` | hidden players are excluded from every leaderboard query |
| Security (change password) | `users.password_hash` | verified against the current password, bcrypt re-hash |
| Your data | none (built in the browser) | JSON download of account, profile, settings; never credentials |

## Low coupling and high cohesion
- Settings owns one table (`player_settings`, migration V23) and never reads another module's tables. A missing row means
  "defaults", so registration does not know Settings exists.
- It has its own enums (`DifficultyPreference`, `TextSize`) instead of importing the game module's `Difficulty`, so a game
  engine change cannot break stored preferences.
- Pure value object `SettingsValues` holds the defaults and change detection; `PlayerSettings` is the JPA mapping;
  `SettingsService` the use cases; `SettingsController` HTTP only.
- One deliberate cross-module read: `LeaderboardQueryRepository` anti-joins `player_settings` to honour the privacy
  switch. Alternative considered: the leaderboard consuming a `SETTINGS_UPDATED` event into its own copy. Rejected for now
  as heavier than the benefit; the join is one indexed `NOT EXISTS`.
- Frontend: sections are separate components over one draft (`PreferencesForm`); profile and password save independently
  because they are different resources.

## Event-driven programming
- Produces `SETTINGS_UPDATED` (names the changed groups only, e.g. `["privacy"]`, never values) and `PASSWORD_CHANGED`
  (ids and time only), through the transactional outbox in the same transaction as the change. An unchanged save emits nothing.
- Consumes nothing. Frontend: saving invalidates the leaderboard cache, because visibility changes the board.

## Interoperability
- REST/JSON, documented in OpenAPI (`@Tag("Settings")`): `GET/PUT/DELETE /api/v1/settings`, `POST /api/v1/settings/password`.
- `PUT` replaces the whole document, so concurrent tabs cannot half-apply each other's edits.
- Errors are RFC 9457 `ProblemDetail` with a `code`; a wrong current password is `400 INCORRECT_PASSWORD`, not 401, because
  the client treats 401 as an expired session and would sign the player out over a typo.

## Virtual identity and security
- The player always comes from the session (`CurrentUserProvider`); no endpoint accepts a player id.
- CSRF protection applies to PUT/DELETE/POST (cookie + `X-XSRF-TOKEN`, as everywhere).
- `/api/v1/settings/password` shares the strict credential rate limit with login (10/min per address) so the password
  check cannot be used as a faster guessing oracle.
- Saving locks the player's profile row (`findByIdForUpdate`), so two tabs cannot both insert the first settings row.
- The new password is checked against the current one and must be 12-72 characters (same rule as registration).
- On sign-out the appearance overrides are removed, so the next person on a shared device sees the defaults.

## Testing
- `SettingsValuesTest`, `SettingsServiceTest` (12 tests): defaults, first save vs update, lock, event contents (no values
  or secrets), no event on an unchanged save, reset, wrong/reused password.
- `SettingsPage.test.tsx`, `logic.test.ts`: all sections render, one save of the whole document, discard, flip-back is
  not dirty, live preview and restore, confirmed reset, save failure keeps edits, load error + retry, profile save and
  validation, password validation / success / server rejection on the right field, data export contents.
- `GameLobbyPage.test.tsx`: the lobby starts on the saved difficulty.

## Known limits
- Notification switches are stored and audited but nothing sends alerts or the weekly summary yet.
- Changing the password does not sign out the player's other sessions (no session registry is configured).
- No account deletion. It would have to cascade through every module and deserves its own design.
- Unsaved-changes protection covers closing/reloading the tab (`beforeunload`), not in-app navigation.
- Migration V23 and the leaderboard `NOT EXISTS` clause have not been run against PostgreSQL in this environment
  (the existing Flyway-backed context tests already fail here at V17, before V23, and need a database).
