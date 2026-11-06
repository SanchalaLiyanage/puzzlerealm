# Virtual identity and security

A player's virtual identity is a `User` (credentials, role) linked one-to-one to a `PlayerProfile` (in-game persona). Ownership of all game data hangs off `PlayerProfile.id`.

```mermaid
sequenceDiagram
  participant C as Client
  participant F as AbuseProtectionFilter
  participant A as AuthServiceImpl
  participant L as LoginAttemptService
  participant S as Spring Security
  C->>F: GET /api/v1/auth/csrf
  F-->>C: XSRF-TOKEN cookie
  C->>F: POST /login (credentials + X-XSRF-TOKEN)
  F->>A: within per-IP limit
  A->>L: isLocked(identifier)?
  A->>S: authenticate (BCrypt)
  S-->>A: principal
  A->>A: rotate session id, save context
  A-->>C: JSESSIONID (HttpOnly, SameSite)
  C->>S: private request with cookie
  S->>S: CurrentPlayer.id() from session, never from the client
```

## Controls and where they live

| Control | Implementation |
| --- | --- |
| Password storage | `BCryptPasswordEncoder(12)`; 12 to 72 character passwords (`RegisterRequest`) |
| Session fixation | `ChangeSessionIdAuthenticationStrategy` on login |
| Cookies | `JSESSIONID` HttpOnly, SameSite=Lax, configurable `Secure` (`SESSION_COOKIE_SECURE=true` in production), 30 minute timeout |
| CSRF | `CookieCsrfTokenRepository` + `X-XSRF-TOKEN` header; the front-end HTTP client bootstraps the token before unsafe requests |
| Identity from the session only | No request DTO has a player id; services call `CurrentPlayer.id()`; repositories are owner-scoped (`findByIdAndPlayerId`) |
| Role-based authorisation | `ADMIN` role: `/api/v1/admin/**` is guarded by a URL rule **and** `@PreAuthorize("hasRole('ADMIN')")`; a PLAYER gets 403 (`AdminSecurityTest`) |
| Brute force, per IP | `AbuseProtectionFilter` (login, register, password change: 10 per minute; other mutations: 60) |
| Brute force, per account | `LoginAttemptService`: 5 consecutive failures lock the account for 15 minutes (`app.security.lockout.*`) |
| No account enumeration | Login failures and locked accounts return the same `Invalid credentials`; every registration conflict returns one generic message |
| Identity audit | `USER_REGISTERED`, `USER_LOGGED_IN`, `ACCOUNT_LOCKED` events with ids only |
| Browser hardening | CSP `default-src 'self'`, frame deny, strict CORS origin with credentials |

Creating an administrator is an operational step, deliberately not exposed through the API:
`UPDATE users SET role = 'ADMIN' WHERE username = '<name>';`

## Social sign-in (Google)

Spring Security `oauth2Login` runs the OpenID Connect authorization-code flow on the server (state, nonce and PKCE; ID-token signature, audience and expiry validated). The SPA navigates to `/oauth2/authorization/google`; on success the backend creates the same HttpOnly session cookie as password login and redirects to `/dashboard`, so no token reaches JavaScript. Failures redirect to `/login?social_error=<fixed code>`.

* **Identity**: accounts are matched by the provider's immutable `(provider, subject)` stored in `external_identities` (migration V25), never by e-mail.
* **No silent linking**: a first-time sign-in whose e-mail already belongs to an account is refused (`email_in_use`). Password sign-up does not verify e-mail ownership, so auto-linking would allow account pre-hijacking.
* **E-mail trust**: Google must report `email_verified`.
* **Passwords**: social accounts get a random, never-disclosed bcrypt hash, so the password form cannot reach them.
* **Optional**: Google is registered only when its client id/secret are set (`GOOGLE_CLIENT_ID`/`GOOGLE_CLIENT_SECRET`). `GET /api/v1/auth/providers` tells the UI whether to enable the button. Register the redirect URI `{backend-origin}/login/oauth2/code/google`; behind a proxy also set `FORWARD_HEADERS_STRATEGY`.

## Alternatives considered

* **JWT**: stateless and easy to scale, but hard to revoke before expiry and exposed to token theft from browser storage. Server-side sessions with HttpOnly cookies can be invalidated at once and are not readable by scripts.
* **Social login as the only option**: removes password handling but locks out players without a Google account and needs external credentials. It is offered as an addition instead (see below).
* **Multi-factor authentication** would be the next hardening step.

## Known limits

The per-IP limiter is in memory and per instance; behind a reverse proxy set `FORWARD_HEADERS_STRATEGY` so client addresses are correct, and use a shared store (for example Redis) when running several instances.

## Profile pictures

A player can upload a profile picture. It is stored **in the database** (`player_avatars`, `BYTEA`), one row per player, in its own table so profile, leaderboard and statistics queries never load image bytes; `player_profiles.avatar_updated_at` is the cheap marker (and cache-busting version) that says a picture exists.

| Endpoint | Behaviour |
| --- | --- |
| `PUT /api/v1/players/me/avatar` (multipart `file`) | Validates and stores/replaces the caller's own picture. The target is always the session player, never a request field. Returns the updated identity with `avatarUrl`. |
| `DELETE /api/v1/players/me/avatar` | Removes it; clients fall back to the built-in `avatarKey` avatar. |
| `GET /api/v1/players/{username}/avatar` | Authenticated read with a strong `ETag` (SHA-256), `If-None-Match` support (304) and a private 7 day cache; the URL carries `?v=<updatedAt>` so a new upload is never masked by the cache. |

Upload controls (`AvatarImagePolicy`, unit tested): type is taken from the file's **magic bytes**, not the client Content-Type or file name; only JPEG, PNG and WebP are accepted (SVG can carry script, GIF can be animated); 2 MB cap (also enforced by `spring.servlet.multipart`, answered with 413); dimensions between 32 and 4096 px are read from the image header without decoding pixels, which stops decompression bombs. Writes fall under the existing CSRF check and the per-IP mutation rate limit. The front end additionally crops to a square and re-encodes to 512 x 512 WebP/JPEG, which also strips EXIF/GPS metadata. Schema change: Flyway `V26__create_player_avatars.sql`.
