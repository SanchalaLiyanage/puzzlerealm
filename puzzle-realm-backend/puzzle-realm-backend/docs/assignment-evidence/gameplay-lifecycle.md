# Gameplay lifecycle

CODEBREAK and Word Scramble sessions are created from server-selected game type/difficulty. Rounds are prepared, initialized, and activated by the server. Submission services lock the owner-scoped session, enforce deadlines and attempt limits, persist idempotent request IDs, and transition game state atomically.

CODEBREAK rules in code: EASY is 3 digits/8 attempts, MEDIUM 4/7, HARD 5/6. Guess validation requires unique digits and preserves leading zeros. Word Scramble returns scrambled letters, not the stored answer.

```mermaid
sequenceDiagram
  participant C as Authenticated player
  participant G as Submission service
  participant DB as PostgreSQL
  C->>G: guess/answer + requestId
  G->>DB: lock owner session and load active round
  G->>DB: find prior requestId
  alt prior request
    DB-->>G: return prior result
  else new request
    G->>DB: persist attempt and transition round/session
  end
  G-->>C: public result only
```

On eligible timeout, the session enters `RECOVERY_PENDING`. Correct Fish Rescue answers resume the source round with configured duration: EASY 60 seconds, MEDIUM 45 seconds, HARD 30 seconds. Reward application is guarded by the challenge/session transaction and should be verified concurrently against PostgreSQL.
