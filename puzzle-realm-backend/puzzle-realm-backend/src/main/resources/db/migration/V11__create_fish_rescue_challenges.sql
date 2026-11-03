CREATE TABLE fish_rescue_challenges (
  id UUID PRIMARY KEY,
  player_id UUID NOT NULL REFERENCES player_profiles(id),
  game_session_id UUID NOT NULL REFERENCES game_sessions(id),
  source_round_id UUID NOT NULL REFERENCES game_rounds(id),
  image_url VARCHAR(2048) NOT NULL,
  expected_fish_count INTEGER NOT NULL CHECK (expected_fish_count >= 0),
  expected_chest_count INTEGER NOT NULL CHECK (expected_chest_count >= 0),
  status VARCHAR(16) NOT NULL CHECK (status IN ('ACTIVE','COMPLETED','FAILED','EXPIRED')),
  created_at TIMESTAMP WITH TIME ZONE NOT NULL,
  expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
  completed_at TIMESTAMP WITH TIME ZONE,
  reward_applied_at TIMESTAMP WITH TIME ZONE,
  CONSTRAINT uk_fish_rescue_challenges_source_round UNIQUE(source_round_id),
  CONSTRAINT ck_fish_rescue_challenge_expiry CHECK (expires_at > created_at)
);
CREATE INDEX idx_fish_rescue_challenges_player ON fish_rescue_challenges(player_id);
CREATE INDEX idx_fish_rescue_challenges_session ON fish_rescue_challenges(game_session_id);
CREATE INDEX idx_fish_rescue_challenges_status ON fish_rescue_challenges(status);
