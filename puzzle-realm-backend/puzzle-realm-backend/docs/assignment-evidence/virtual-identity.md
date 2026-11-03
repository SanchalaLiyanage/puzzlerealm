# Virtual identity and security evidence

`AuthenticatedUser` is the authenticated principal. `CurrentUserProvider.userId()` derives the user ID from Spring Security; services resolve `PlayerProfile` by that user ID and use `PlayerProfile.id` for `GameSession`, Fish Rescue, CODEBREAK, and Word Scramble ownership checks.

Client payloads do not provide a player identifier for game actions. Repository methods such as `findByIdAndPlayerId` and `findByIdAndPlayerIdForUpdate` scope reads and mutations to the authenticated player.

```mermaid
sequenceDiagram
  participant C as Client
  participant A as Auth service
  participant S as Spring Security
  participant P as PlayerProfile
  C->>A: POST login (credentials + CSRF)
  A->>S: authenticate and rotate session ID
  A-->>C: JSESSIONID cookie
  C->>S: private request with session
  S->>P: resolve profile from authenticated user
  P-->>C: only owner-scoped data
```

Controls implemented: BCrypt password hashing, session fixation rotation, logout invalidation, CSRF cookie/header protection, HttpOnly/SameSite session cookies, configurable Secure cookies, strict configured CORS origin, validation constraints, and local mutation/authentication rate limits.

Verification status: implemented but not verified in this workspace. Cross-player and CSRF tests must run against the current build before acceptance.
