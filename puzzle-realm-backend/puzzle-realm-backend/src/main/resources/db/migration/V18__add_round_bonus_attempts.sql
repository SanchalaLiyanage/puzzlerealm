-- Fish Rescue can restore a few guesses when a round ended because attempts ran out.
ALTER TABLE game_rounds ADD COLUMN bonus_attempts INTEGER NOT NULL DEFAULT 0;
ALTER TABLE game_rounds ADD COLUMN attempts_exhausted BOOLEAN NOT NULL DEFAULT FALSE;
