-- Leaderboard read model: an append-only ledger with one row per score award. Rankings are aggregated from it,
-- and the time filters use awarded_at (the moment the score was actually earned), never the row's insert time.
CREATE TABLE score_awards (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL,
    player_id UUID NOT NULL REFERENCES player_profiles(id),
    game_type VARCHAR(32) NOT NULL CHECK (game_type IN ('CODEBREAK','WORD_SCRAMBLE','OCEAN_QUEST')),
    points INTEGER NOT NULL CHECK (points > 0),
    awarded_at TIMESTAMP WITH TIME ZONE NOT NULL,
    -- One outbox delivery can award points at most once, however often it is redelivered.
    CONSTRAINT uk_score_awards_event UNIQUE (event_id)
);
CREATE INDEX idx_score_awards_game_time ON score_awards(game_type, awarded_at);
CREATE INDEX idx_score_awards_time ON score_awards(awarded_at);
CREATE INDEX idx_score_awards_player ON score_awards(player_id);

-- Backfill from outbox rows that were already delivered before this consumer existed (same event ids, so a later
-- redelivery of any of them is still a no-op).
INSERT INTO score_awards (id, event_id, player_id, game_type, points, awarded_at)
SELECT gen_random_uuid(), o.id, (o.payload::jsonb ->> 'playerId')::uuid, s.game_type, (o.payload::jsonb ->> 'earnedScore')::int, o.created_at
FROM domain_event_outbox o
JOIN game_sessions s ON s.id = (o.payload::jsonb ->> 'sessionId')::uuid
WHERE o.event_type = 'ROUND_SOLVED' AND o.status = 'COMPLETED'
  AND s.game_type IN ('CODEBREAK','WORD_SCRAMBLE') AND (o.payload::jsonb ->> 'earnedScore')::int > 0
ON CONFLICT (event_id) DO NOTHING;

INSERT INTO score_awards (id, event_id, player_id, game_type, points, awarded_at)
SELECT gen_random_uuid(), o.id, (o.payload::jsonb ->> 'playerId')::uuid, 'OCEAN_QUEST', (o.payload::jsonb ->> 'points')::int, o.created_at
FROM domain_event_outbox o
WHERE o.event_type = 'OCEAN_QUEST_CHALLENGE_SOLVED' AND o.status = 'COMPLETED' AND (o.payload::jsonb ->> 'points')::int > 0
ON CONFLICT (event_id) DO NOTHING;
