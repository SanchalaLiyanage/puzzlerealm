-- Rewards bounded context. Points are an append-only ledger (EARN rows come from domain events, SPEND rows from
-- redemptions); the balance is always derived, never stored, so it cannot drift from the history.
CREATE TABLE reward_ledger_entries (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES player_profiles(id),
    entry_type VARCHAR(16) NOT NULL CHECK (entry_type IN ('EARN','SPEND')),
    points INTEGER NOT NULL CHECK (points > 0),
    source VARCHAR(32) NOT NULL,
    -- Set for EARN rows: one outbox delivery can credit points at most once, however often it is redelivered.
    event_id UUID,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_reward_ledger_event UNIQUE (event_id)
);
CREATE INDEX idx_reward_ledger_player ON reward_ledger_entries(player_id, entry_type);

CREATE TABLE reward_redemptions (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES player_profiles(id),
    reward_code VARCHAR(32) NOT NULL,
    cost INTEGER NOT NULL CHECK (cost > 0),
    redeemed_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_reward_redemptions_player ON reward_redemptions(player_id, redeemed_at);

CREATE TABLE reward_achievement_unlocks (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES player_profiles(id),
    code VARCHAR(32) NOT NULL,
    unlocked_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_reward_achievement_player_code UNIQUE (player_id, code)
);

-- Credit everything already scored before this consumer existed (same event ids, so a later redelivery is a no-op).
INSERT INTO reward_ledger_entries (id, player_id, entry_type, points, source, event_id, occurred_at)
SELECT gen_random_uuid(), player_id, 'EARN', points, game_type, event_id, awarded_at FROM score_awards;
